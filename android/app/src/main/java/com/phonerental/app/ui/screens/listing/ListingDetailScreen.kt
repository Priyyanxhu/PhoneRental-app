package com.phonerental.app.ui.screens.listing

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.remote.dto.DeliveryAddressDto
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.util.InvoiceExtractor
import com.phonerental.app.util.ShareUtils
import java.io.File
import com.phonerental.app.viewmodel.ContractViewModel
import com.phonerental.app.viewmodel.ListingViewModel

@Composable
fun ListingDetailScreen(
    listingId: String,
    onRentRequested: (String) -> Unit,
    onBack: () -> Unit,
    listingViewModel: ListingViewModel = hiltViewModel(),
    contractViewModel: ContractViewModel = hiltViewModel(),
) {
    val state by listingViewModel.state.collectAsState()
    val contractState by contractViewModel.state.collectAsState()
    val listing = state.selectedListing
    val context = LocalContext.current

    // Multi-Step State:
    // Step 1: Device Details (NO PHOTO), RAM/Storage/Color MCQ, Rent Matrix & Legal 5-Month Agreement
    // Step 2: Hardware MCQ Diagnostics (WiFi, Battery, Speaker, Power/Volume Buttons, Charging Port, Mic, Vibrator, Cameras)
    // Step 3: Invoice Billing Upload (File/PDF or Live Camera Photo) & 15-Digit IMEI Entry
    var currentStep by remember { mutableIntStateOf(1) }

    LaunchedEffect(listingId) {
        if (!listingId.startsWith("demo-")) {
            listingViewModel.loadListing(listingId)
        }
    }

    LaunchedEffect(contractState.createdContractId) {
        contractState.createdContractId?.let { onRentRequested(it) }
    }

    val demoDevice = remember(listingId) {
        DemoCatalog.getDeviceById(listingId)
    }

    val activeListing = if (!listingId.startsWith("demo-")) listing else null

    // Owner confirms a handover: the courier picks the phone up from their
    // address. Everyone else is renting it, so the phone is delivered to them.
    val currentUserId by listingViewModel.currentUserId.collectAsState()
    val isOwnerListing = activeListing != null && currentUserId != null &&
        activeListing.lender_id == currentUserId

    val isIPhone16 = activeListing?.let { it.brand.contains("Apple", ignoreCase = true) || it.model.contains("16") }
        ?: (demoDevice.brand.contains("Apple", ignoreCase = true) || demoDevice.title.contains("16") || listingId.contains("apple", ignoreCase = true) || listingId.contains("16"))

    val deviceBrand = activeListing?.brand ?: demoDevice.brand.ifEmpty { if (isIPhone16) "Apple" else "Samsung" }
    val deviceModel = activeListing?.model ?: demoDevice.model.ifEmpty { if (isIPhone16) "iPhone 16" else "Galaxy S25+" }

    val title = if (activeListing != null) {
        "${activeListing.brand} ${activeListing.model}"
    } else if (demoDevice.title.isNotBlank()) {
        demoDevice.title
    } else if (isIPhone16) {
        "iPhone 16 • 128 GB"
    } else {
        "Galaxy S25+ • 256 GB"
    }

    // Dynamic Phone-Specific Spec Config (RAM, Storage, Colors matching exact phone model)
    val catalogVersion = DemoCatalog.catalogVersion
    val modelSpecConfig = remember(deviceBrand, deviceModel, catalogVersion) {
        DemoCatalog.getPhoneSpecsForModel(deviceBrand, deviceModel)
    }

    // Step 1 State: Radio Variants (Click-Only Format matching Image 2)
    var ram by remember(modelSpecConfig) { mutableStateOf(modelSpecConfig.ramOptions.firstOrNull() ?: "8 GB") }
    var storage by remember(modelSpecConfig) { mutableStateOf(modelSpecConfig.storageOptions.firstOrNull() ?: "256 GB") }
    var colorVariant by remember(modelSpecConfig) { mutableStateOf(modelSpecConfig.colorOptions.firstOrNull() ?: "Navy Blue") }

    // Step 1 Legal Agreement State
    var agreedMonths by remember { mutableStateOf<Int?>(null) }
    var lockInError by remember { mutableStateOf<String?>(null) }
    var conditionError by remember { mutableStateOf<String?>(null) }

    // Step 2 MCQ Hardware Diagnostic State Variables (Click-Only Format matching Image 2)
    var isWifiWorking by remember { mutableStateOf("Yes") }
    var isBatteryFaulty by remember { mutableStateOf("No (Battery Healthy)") }
    var isSpeakerFaulty by remember { mutableStateOf("Yes (Speaker Loud & Clear)") }
    var isPowerButtonPresent by remember { mutableStateOf("Yes") }
    var isPowerButtonWorking by remember { mutableStateOf("Yes") }
    var areVolumeButtonsWorking by remember { mutableStateOf("Yes") }
    var isChargingPortWorking by remember { mutableStateOf("Yes") }
    var isMicrophoneWorking by remember { mutableStateOf("Yes") }
    var isVibratorWorking by remember { mutableStateOf("Yes") }
    var canReceiveCalls by remember { mutableStateOf("Yes") }
    var isTouchWorking by remember { mutableStateOf("Yes") }
    var isScreenOriginal by remember { mutableStateOf("Yes") }
    var areCamerasWorking by remember { mutableStateOf("Yes") }
    var scratchesCondition by remember { mutableStateOf("Mint / Zero Scratches") }
    var waterDamage by remember { mutableStateOf("No (Never)") }
    var screenReplaced by remember { mutableStateOf("No (Original Screen)") }
    var batteryHealth by remember { mutableStateOf("90-100%") }

    // Step 3 Invoice Upload & IMEI State
    var hasOriginalBox by remember { mutableStateOf("Yes") }
    var hasOriginalCharger by remember { mutableStateOf("Yes") }
    var imeiNumber by remember { mutableStateOf("") }
    var purchaseDateInput by remember { mutableStateOf("") }
    var purchasePriceInput by remember { mutableStateOf("") }
    var invoiceFileName by remember { mutableStateOf("") }
    var rentalMonths by remember { mutableStateOf(5) }
    val lockInAgreed = agreedMonths == rentalMonths

    // Pre-select the lease term the lender offered on this listing.
    LaunchedEffect(activeListing?.id) {
        val offered = activeListing?.rental_months
        if (offered != null && offered in 5..24) rentalMonths = offered
    }
    var isLivePhotoCaptured by remember { mutableStateOf(false) }
    var invoiceFile by remember { mutableStateOf<File?>(null) }
    var extractionMessage by remember { mutableStateOf<String?>(null) }
    var step3Error by remember { mutableStateOf<String?>(null) }

    // Doorstep delivery address captured with the rental request so Shiprocket
    // can start the pickup immediately after the lease is confirmed.
    var deliveryRecipient by remember { mutableStateOf("") }
    var deliveryPhone by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }
    var deliveryLandmark by remember { mutableStateOf("") }
    var deliveryCity by remember { mutableStateOf("Mumbai") }
    var deliveryStateName by remember { mutableStateOf("Maharashtra") }
    var deliveryPincode by remember { mutableStateOf("") }
    var deliveryError by remember { mutableStateOf<String?>(null) }
    val deliveryAddressValid = deliveryAddress.isNotBlank() &&
        deliveryPincode.length == 6 && deliveryPincode.all { it.isDigit() }

    val invoiceGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val file = File(context.cacheDir, "invoice_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                if (file.exists() && file.length() > 0) {
                    invoiceFile = file
                    invoiceFileName = file.name
                    isLivePhotoCaptured = true
                    extractionMessage = null
                } else {
                    extractionMessage = "Could not read selected invoice image."
                }
            } catch (e: Exception) {
                extractionMessage = "Failed to load invoice: ${e.message}"
            }
        }
    }

    // Rejection Gate & Delivery Process Dialog States
    var showRejectionDialog by remember { mutableStateOf(false) }
    var showDeliverySuccessDialog by remember { mutableStateOf(false) }

    // Dynamic Qualification Inspector (Evaluates all 14 MCQ hardware diagnostic checks)
    val detectedIssues = remember(
        isWifiWorking, isBatteryFaulty, isSpeakerFaulty, isPowerButtonPresent,
        isPowerButtonWorking, areVolumeButtonsWorking, isChargingPortWorking,
        isMicrophoneWorking, isVibratorWorking, canReceiveCalls, isTouchWorking,
        isScreenOriginal, areCamerasWorking, scratchesCondition, hasOriginalBox,
        hasOriginalCharger, waterDamage, screenReplaced, batteryHealth
    ) {
        val list = mutableListOf<String>()
        if (scratchesCondition.contains("Dents", ignoreCase = true) || scratchesCondition.contains("Marks", ignoreCase = true)) {
            list.add("Physical Body Has Visible Dents / Marks")
        }
        if (scratchesCondition.contains("Minor", ignoreCase = true)) {
            list.add("Physical Body Has Visible Scratches")
        }
        if (areCamerasWorking == "No") {
            list.add("Front or Back Camera is Not Working")
        }
        if (isWifiWorking == "No") {
            list.add("WiFi Connectivity Faulty")
        }
        if (isBatteryFaulty.startsWith("Yes")) {
            list.add("Battery is Faulty / Draining Excessively")
        }
        if (isSpeakerFaulty.startsWith("No")) {
            list.add("Main Speaker Audio Muffled or Faulty")
        }
        if (isPowerButtonPresent == "No" || isPowerButtonWorking == "No") {
            list.add("Power Button Missing or Not Working")
        }
        if (areVolumeButtonsWorking == "No") {
            list.add("Volume Up/Down Buttons Faulty")
        }
        if (isChargingPortWorking == "No") {
            list.add("Charging Port Damaged or Loose")
        }
        if (isMicrophoneWorking == "No") {
            list.add("Microphone Voice Clarity Faulty")
        }
        if (isVibratorWorking == "No") {
            list.add("Vibration Haptic Motor Faulty")
        }
        if (canReceiveCalls == "No") {
            list.add("Cellular SIM / Network Calls Not Working")
        }
        if (isTouchWorking == "No") {
            list.add("Touch Screen Responsiveness Defect")
        }
        if (isScreenOriginal == "No") {
            list.add("Screen is Not Original OEM Factory Display")
        }
        if (hasOriginalBox == "No") {
            list.add("Original Factory Packaging Box Missing")
        }
        if (hasOriginalCharger == "No") {
            list.add("Original Fast Charger & Cable Missing")
        }
        if (waterDamage.startsWith("Yes")) {
            list.add("Water / Liquid Damage Reported")
        }
        if (screenReplaced.startsWith("Yes")) {
            list.add("Screen Has Been Replaced (Not Original)")
        }
        if (batteryHealth == "Below 80%") {
            list.add("Battery Health Below 80%")
        }
        list
    }

    // Dynamic Rent Calculation Engine (RAM & Storage Upgrade Matrix)
    val baseRetailPrice = activeListing?.purchase_price ?: demoDevice.retailPrice.takeIf { it > 0 } ?: 0.0
    val hasRetailPrice = baseRetailPrice > 0.0

    val baseTierRent = if (modelSpecConfig.baseMonthlyRent > 0) {
        modelSpecConfig.baseMonthlyRent
    } else when {
        baseRetailPrice <= 0.0 -> 0.0
        baseRetailPrice in 30000.0..<40000.0 -> 1500.0
        baseRetailPrice in 40000.0..<50000.0 -> 2000.0
        baseRetailPrice in 50000.0..60000.0 -> 2500.0
        baseRetailPrice < 30000.0 -> 1000.0
        baseRetailPrice > 60000.0 -> 3000.0
        else -> 1500.0
    }

    val ramBonus = when {
        ram.contains("16") || ram.contains("24") -> 300.0
        ram.contains("12") -> 150.0
        else -> 0.0
    }

    val storageBonus = when {
        storage.contains("1 TB") || storage.contains("1TB") -> 750.0
        storage.contains("512") -> 450.0
        storage.contains("256") -> 200.0
        else -> 0.0
    }

    val baseRent = if ((activeListing != null) && (activeListing.base_monthly_rent > 0)) {
        activeListing.base_monthly_rent
    } else {
        baseTierRent + ramBonus + storageBonus
    }

    // Mirrors backend rule: 30% discount applies only when the phone is > 8 months old.
    val (monthlyRent, ageDiscountApplied) = if (purchaseDateInput.length == 10) {
        DateUtils.previewMonthlyRent(purchaseDateInput, baseRent)
    } else {
        baseRent to false
    }
    val discountAmount = baseRent - monthlyRent
    val deposit = monthlyRent * 2
    val netLenderPayout = monthlyRent
    val totalLeasePayout = netLenderPayout * rentalMonths

    // Teal Theme Colors matching Image 2
    val tealPrimary = Color(0xFF2DD4BF)
    val tealDark = Color(0xFF0D9488)

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Device Details",
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Header matching Image 2
            Text(
                text = if (currentStep == 1) "Tell us more about your device?" else if (currentStep == 2) "Hardware MCQ Diagnostics" else "Invoice Billing & IMEI Proof",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (currentStep == 1) "Please answer a few questions about your device." else if (currentStep == 2) "Tap MCQ choices for WiFi, battery, speaker, buttons & cameras." else "Upload invoice PDF or live camera photo & enter IMEI.",
                fontSize = 13.sp,
                color = Color(0xFF64748B)
            )



            Spacer(modifier = Modifier.height(16.dp))

            StepProgressBar(
                steps = listOf("Device & Agreement", "Condition & Proof", "Invoice"),
                currentStep = currentStep
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Selected Device Name Card (NO PHOTO SHOWN AS REQUESTED)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Smartphone,
                        contentDescription = null,
                        tint = tealDark,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "$ram RAM • $storage Storage • $colorVariant",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tealDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // PhoneRent inspection flagged this device faulty and is returning it;
            // the receiver pays the delivery charge to the courier (COD).
            val faultyReturn = activeListing
            if (faultyReturn != null && !faultyReturn.return_status.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF7ED),
                    border = BorderStroke(1.dp, Color(0xFFFDBA74)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Phone found faulty — returning to you",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9A3412)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val codAmount = (faultyReturn.return_cod_amount ?: 0.0).toInt()
                        val awbLine = faultyReturn.return_waybill?.let { " · AWB $it" } ?: ""
                        Text(
                            when (faultyReturn.return_status) {
                                "booked" -> "Return shipment booked$awbLine. Pay ₹$codAmount in cash to the courier on delivery (COD)."
                                "awaiting_address" -> "Share your full return address with PhoneRent to book the return. COD delivery charge: ₹$codAmount."
                                "booking_failed" -> "Return booking is pending with the courier and will be retried. COD: ₹$codAmount."
                                else -> "Return status: ${faultyReturn.return_status} · COD ₹$codAmount"
                            },
                            fontSize = 12.sp,
                            color = Color(0xFF7C2D12),
                            lineHeight = 16.sp
                        )
                        faultyReturn.return_reason?.takeIf { it.isNotBlank() }?.let {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Reason: $it", fontSize = 11.sp, color = Color(0xFF9A3412))
                        }
                        faultyReturn.return_waybill?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Track AWB: $it",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tealDark
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // STEP 1: DEVICE VARIANTS, RENT MATRIX & LEGAL 5-MONTH AGREEMENT
            if (currentStep == 1) {
                // 1. RAM Capacity Question
                RadioQuestionCard(
                    title = "What is the RAM capacity of your device?",
                    subCaption = "Select the official RAM variant of your smartphone.",
                    options = modelSpecConfig.ramOptions,
                    selectedOption = ram,
                    onSelect = { ram = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 2. Storage Capacity Question
                RadioQuestionCard(
                    title = "What is the internal storage capacity?",
                    subCaption = "Select the built-in storage size.",
                    options = modelSpecConfig.storageOptions,
                    selectedOption = storage,
                    onSelect = { storage = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 3. Color Variant Question (Phone Specific Colors)
                RadioQuestionCard(
                    title = "What color is your device?",
                    subCaption = "Select the original factory color of your phone.",
                    options = modelSpecConfig.colorOptions,
                    selectedOption = colorVariant,
                    onSelect = { colorVariant = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Dynamic Rent & Payout Matrix Card
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dynamic Variant Rent Calculation", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Surface(shape = RoundedCornerShape(6.dp), color = SuccessBadgeBg) {
                                Text("Variant Matrix", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val usingTierRent = activeListing == null || activeListing.base_monthly_rent <= 0
                        if (usingTierRent) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Base Retail Tier Rent:", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text("₹${baseTierRent.toInt()}/mo", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                            }
                            if (ramBonus > 0 || storageBonus > 0) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("RAM & Storage Upgrade Bonus ($ram / $storage):", fontSize = 11.5.sp, color = tealDark)
                                    Text("+₹${(ramBonus + storageBonus).toInt()}/mo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = tealDark)
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Listed Base Rent:", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text("₹${baseRent.toInt()}/mo", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                            }
                        }
                        if (ageDiscountApplied) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Age Depreciation Discount (30%):", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text("-₹${discountAmount.toInt()}/mo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = BorderLight)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text("NET MONTHLY PAYOUT TO YOU", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                                Text("₹${netLenderPayout.toInt()} / month", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextDark)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$rentalMonths-Month Total Lease", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                 Text("₹${totalLeasePayout.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("₹${deposit.toInt()} Refundable Security Deposit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Interactive Official 3-Segment Lease Pricing Matrix Table
                LeasePricingMatrixTable()

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { currentStep = 2 },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tealPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Continue to MCQ Diagnostics", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            } else if (currentStep == 2) {
                // STEP 2: HARDWARE MCQ DIAGNOSTICS PAGE (WiFi, Battery, Speaker, Power/Volume Buttons, Charging Port, Mic, Vibrator)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { currentStep = 1 }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back to Device Details & Agreement", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // MCQ 1: WiFi Working
                RadioQuestionCard(
                    title = "1. Is WiFi working properly?",
                    subCaption = "Check wireless network connectivity and signal reception.",
                    options = listOf("Yes", "No"),
                    selectedOption = isWifiWorking,
                    onSelect = { isWifiWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 2: Battery Faulty
                RadioQuestionCard(
                    title = "2. Is the battery faulty or draining excessively?",
                    subCaption = "Check battery backup performance and charging stability.",
                    options = listOf("No (Battery Healthy)", "Yes (Faulty Battery)"),
                    selectedOption = isBatteryFaulty,
                    onSelect = { isBatteryFaulty = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 3: Speaker Faulty
                RadioQuestionCard(
                    title = "3. Is the main speaker working loud and clear?",
                    subCaption = "Check media and ringtone audio clarity.",
                    options = listOf("Yes (Speaker Loud & Clear)", "No (Muffled/Faulty)"),
                    selectedOption = isSpeakerFaulty,
                    onSelect = { isSpeakerFaulty = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 4: Power Button Present
                RadioQuestionCard(
                    title = "4. Is the Power Button present on the phone?",
                    subCaption = "Check physical side power key presence.",
                    options = listOf("Yes", "No"),
                    selectedOption = isPowerButtonPresent,
                    onSelect = { isPowerButtonPresent = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 5: Power Button Working
                RadioQuestionCard(
                    title = "5. Is the Power Button working and clicky?",
                    subCaption = "Check if power key locks/unlocks display normally.",
                    options = listOf("Yes", "No"),
                    selectedOption = isPowerButtonWorking,
                    onSelect = { isPowerButtonWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 6: Volume Buttons Working
                RadioQuestionCard(
                    title = "6. Are the Volume Up & Down buttons working?",
                    subCaption = "Check physical volume adjustment controls.",
                    options = listOf("Yes", "No"),
                    selectedOption = areVolumeButtonsWorking,
                    onSelect = { areVolumeButtonsWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 7: Charging Port Working
                RadioQuestionCard(
                    title = "7. Is the charging port working properly?",
                    subCaption = "Check USB/Type-C/Lightning cable connection stability.",
                    options = listOf("Yes", "No"),
                    selectedOption = isChargingPortWorking,
                    onSelect = { isChargingPortWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 8: Microphone Working
                RadioQuestionCard(
                    title = "8. Is the microphone working clearly?",
                    subCaption = "Check voice recording and call mic clarity.",
                    options = listOf("Yes", "No"),
                    selectedOption = isMicrophoneWorking,
                    onSelect = { isMicrophoneWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 9: Vibrator Working
                RadioQuestionCard(
                    title = "9. Is the vibration motor working?",
                    subCaption = "Check haptic feedback vibration for calls and notifications.",
                    options = listOf("Yes", "No"),
                    selectedOption = isVibratorWorking,
                    onSelect = { isVibratorWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 10: Make and Receive Calls
                RadioQuestionCard(
                    title = "10. Are you able to make and receive calls?",
                    subCaption = "Check your device for cellular network connectivity issues.",
                    options = listOf("Yes", "No"),
                    selectedOption = canReceiveCalls,
                    onSelect = { canReceiveCalls = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 11: Touch Screen Working
                RadioQuestionCard(
                    title = "11. Is your device's touch screen working properly?",
                    subCaption = "Check the touch screen functionality of your phone.",
                    options = listOf("Yes", "No"),
                    selectedOption = isTouchWorking,
                    onSelect = { isTouchWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 12: Screen Original
                RadioQuestionCard(
                    title = "12. Is your phone's screen original?",
                    subCaption = "Pick 'Yes' if screen was never changed or was changed by authorized service center.",
                    options = listOf("Yes", "No"),
                    selectedOption = isScreenOriginal,
                    onSelect = { isScreenOriginal = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 13: Front & Back Cameras
                RadioQuestionCard(
                    title = "13. Are both Front and Back cameras working properly?",
                    subCaption = "Check both camera lenses for photo, video clarity & focus.",
                    options = listOf("Yes", "No"),
                    selectedOption = areCamerasWorking,
                    onSelect = { areCamerasWorking = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 14: Scratches & Dents
                RadioQuestionCard(
                    title = "14. Does your phone have any scratches or dents?",
                    subCaption = "Inspect physical chassis and glass condition.",
                    options = listOf("Mint / Zero Scratches", "Minor Micro-Scratches", "Visible Dents / Marks"),
                    selectedOption = scratchesCondition,
                    onSelect = { scratchesCondition = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 15: Water Damage
                RadioQuestionCard(
                    title = "15. Has the phone ever had water damage?",
                    subCaption = "Check for liquid damage indicators or corrosion.",
                    options = listOf("No (Never)", "Yes (Water Damaged)"),
                    selectedOption = waterDamage,
                    onSelect = { waterDamage = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 16: Screen Replacement
                RadioQuestionCard(
                    title = "16. Has the screen ever been replaced?",
                    subCaption = "Original OEM display only accepted.",
                    options = listOf("No (Original Screen)", "Yes (Replaced)"),
                    selectedOption = screenReplaced,
                    onSelect = { screenReplaced = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // MCQ 17: Battery Health
                RadioQuestionCard(
                    title = "17. What is the battery health percentage?",
                    subCaption = "Check in Settings > Battery.",
                    options = listOf("90-100%", "80-89%", "Below 80%"),
                    selectedOption = batteryHealth,
                    onSelect = { batteryHealth = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (conditionError != null) {
                    Text(conditionError!!, fontSize = 12.sp, color = Danger, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Step 2 Button to Step 3
                Button(
                    onClick = {
                        if (detectedIssues.isNotEmpty()) {
                            showRejectionDialog = true
                        } else {
                            currentStep = 3
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tealPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Continue to Invoice & IMEI Proof", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                // STEP 3: INVOICE UPLOAD (FILE/PDF OR LIVE CAMERA) & IMEI PROOF PAGE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { currentStep = 2 }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back to MCQ Diagnostics", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 1. IMEI Number Entry Card
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enter 15-Digit IMEI Number ", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("*", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Danger)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Dial *#06# on your smartphone dialer to view your exact IMEI number.", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = imeiNumber,
                            onValueChange = { imeiNumber = it.filter { c -> c.isDigit() }.take(15) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = ImeiVisualTransformation(),
                            trailingIcon = {
                                if (imeiNumber.length == 15) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Original Box & Charger MCQ Questions (2-column side-by-side with black border)
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Do you have the original packaging box?", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("Original factory box with matching IMEI label.", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ListingYesNoPill(
                                text = "Yes",
                                isSelected = hasOriginalBox == "Yes",
                                modifier = Modifier.weight(1f),
                                onClick = { hasOriginalBox = "Yes" }
                            )
                            ListingYesNoPill(
                                text = "No",
                                isSelected = hasOriginalBox == "No",
                                modifier = Modifier.weight(1f),
                                onClick = { hasOriginalBox = "No" }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Do you have the original charger?", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("Original fast charger and power cable.", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ListingYesNoPill(
                                text = "Yes",
                                isSelected = hasOriginalCharger == "Yes",
                                modifier = Modifier.weight(1f),
                                onClick = { hasOriginalCharger = "Yes" }
                            )
                            ListingYesNoPill(
                                text = "No",
                                isSelected = hasOriginalCharger == "No",
                                modifier = Modifier.weight(1f),
                                onClick = { hasOriginalCharger = "No" }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Rental Duration Selection
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Rental Duration (Months) *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Select for how many months you want to rent this phone (minimum 5 months).", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 6, 9, 12).forEach { m ->
                                val sel = rentalMonths == m
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) tealDark else Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, if (sel) tealDark else BorderLight),
                                    modifier = Modifier.clickable { rentalMonths = m }
                                ) {
                                    Text("$m mo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else TextDark, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                }
                            }
                        }
                        if (!lockInAgreed) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AlertLight,
                                border = BorderStroke(1.dp, AlertDark.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            agreedMonths = rentalMonths
                                            lockInError = null
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = false,
                                        onCheckedChange = {
                                            agreedMonths = rentalMonths
                                            lockInError = null
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Re-accept the $rentalMonths-month lease agreement to continue",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AlertDark
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Purchase Invoice Upload (PDF / Document File OR Live Camera Photo)
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Description, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Purchase Invoice / Bill Proof *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Upload invoice PDF/file or capture a live photo of your bill using camera.", fontSize = 11.5.sp, color = Color(0xFF64748B))

                        Spacer(modifier = Modifier.height(12.dp))

                        // Option A: Upload File / PDF Button
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftBluePill,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    invoiceFileName = "Invoice_${deviceBrand.lowercase()}_uploaded.pdf"
                                    invoiceFile = File(context.cacheDir, invoiceFileName)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Upload Invoice File (PDF / Document)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Text("Selected: $invoiceFileName", fontSize = 10.5.sp, color = BrandBlue)
                                }
                                Icon(Icons.Outlined.FileUpload, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Option B: Live Camera Photo Upload Button
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SuccessBadgeBg,
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    invoiceGalleryLauncher.launch("image/*")
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Take Live Photo of Invoice (Camera)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                                    Text(
                                        if (isLivePhotoCaptured) "✓ Live Camera Photo Captured" else "Tap to open camera & capture bill photo",
                                        fontSize = 10.5.sp,
                                        color = DarkGreenText
                                    )
                                }
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Extract details from invoice
                        Button(
                            onClick = {
                                val f = invoiceFile
                                if (f == null) {
                                    extractionMessage = "Capture or select an invoice image first."
                                } else {
                                    InvoiceExtractor.extractFromFile(f) { extracted ->
                                        extracted.imei?.let { imeiNumber = it }
                                        extracted.purchaseDate?.let { purchaseDateInput = it }
                                        extracted.purchasePrice?.let { purchasePriceInput = it.toInt().toString() }
                                        extractionMessage = "Invoice details extracted. Please verify before submitting."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Extract Details from Invoice (OCR)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }

                        extractionMessage?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(it, fontSize = 11.sp, color = BrandBlue)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Purchase Date (YYYY-MM-DD)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = purchaseDateInput,
                                    onValueChange = { purchaseDateInput = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Invoice Price (₹)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = purchasePriceInput,
                                    onValueChange = { purchasePriceInput = it.filter { c -> c.isDigit() } },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. 📜 5-MONTH BINDING LEGAL PHONE LEASE AGREEMENT (Structured Box at bottom of Step 3)
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, if (lockInAgreed) tealDark else (if (lockInError != null) Danger else BorderLight)),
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
                                Icon(Icons.Outlined.Gavel, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "📜 $rentalMonths-MONTH BINDING LEGAL LEASE AGREEMENT",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = SoftBluePill) {
                                Text(
                                    text = "IT Act 2000 • Sec 10A",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = BorderLight, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Clause 1: Mandatory Lock-in
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("1. ", fontSize = 12.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                            Text(
                                text = "Mandatory $rentalMonths-Month Lease Term: You agree to lease your smartphone ($title, IMEI: ${imeiNumber.ifEmpty { "15-Digit" }}) to PhoneRent for a mandatory $rentalMonths-month lock-in period under Section 10A of the Indian IT Act 2000 & Indian Contract Act 1872.",
                                fontSize = 11.5.sp,
                                color = TextDark,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Clause 2: Guaranteed Rent Payout
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("2. ", fontSize = 12.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                            Text(
                                text = "Guaranteed App Owner Rent Payout: App Owner guarantees monthly lease rent payout of ₹${netLenderPayout.toInt()}/month (Total $rentalMonths-Month Lease Payout: ₹${totalLeasePayout.toInt()}) credited directly to your bank account on the 1st of every month.",
                                fontSize = 11.5.sp,
                                color = TextDark,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Clause 3: Device Safety & Escrow Deposit
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("3. ", fontSize = 12.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                            Text(
                                text = "Device Safety & Doorstep Inspection: App Owner assumes 100% liability for physical safety, doorstep logistics, and return verification upon lease completion. Security deposit of ₹${deposit.toInt()} is held safely in escrow.",
                                fontSize = 11.5.sp,
                                color = TextDark,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Digital Checkbox Row
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (lockInAgreed) SuccessBadgeBg else LightBg,
                            border = BorderStroke(1.dp, if (lockInAgreed) SuccessGreen.copy(alpha = 0.5f) else BorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    agreedMonths = if (lockInAgreed) null else rentalMonths
                                    if (agreedMonths != null) lockInError = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = lockInAgreed,
                                    onCheckedChange = {
                                        agreedMonths = if (it) rentalMonths else null
                                        if (it) lockInError = null
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = tealDark)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "I have read, understood, and digitally sign & accept this $rentalMonths-Month Legal Lease Agreement *",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (lockInError != null) Danger else (if (lockInAgreed) DarkGreenText else TextDark)
                                )
                            }
                        }

                        if (lockInError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = lockInError!!,
                                fontSize = 11.sp,
                                color = Danger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                contractState.error?.let { err ->
                    ErrorBanner(err)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                step3Error?.let { err ->
                    ErrorBanner(err)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Final Submission Button
                Button(
                    onClick = {
                        step3Error = null
                        if (!lockInAgreed) {
                            lockInError = "Please check and accept the $rentalMonths-month legal agreement."
                            step3Error = "Accept the $rentalMonths-month legal lease agreement to continue."
                            return@Button
                        }
                        if (activeListing == null) {
                            step3Error = "This is a catalog preview. Open a live listing to request a rental."
                            return@Button
                        }
                        if (agreedMonths != rentalMonths) {
                            step3Error = "Re-accept the $rentalMonths-month lease agreement above."
                            return@Button
                        }
                        if (imeiNumber.trim().length != 15) {
                            step3Error = "Enter the valid 15-digit IMEI (dial *#06# to check)."
                            return@Button
                        }
                        if (purchaseDateInput.trim().length != 10) {
                            step3Error = "Enter the purchase date as YYYY-MM-DD."
                            return@Button
                        }
                        if (purchasePriceInput.toDoubleOrNull() == null || purchasePriceInput.toDouble() <= 0) {
                            step3Error = "Enter the invoice price from your bill."
                            return@Button
                        }
                        if (invoiceFile == null) {
                            step3Error = "Upload your purchase invoice to continue."
                            return@Button
                        }
                        if (detectedIssues.isNotEmpty()) {
                            showRejectionDialog = true
                        } else {
                            showDeliverySuccessDialog = true
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tealPrimary,
                        contentColor = Color.White
                    ),
                    enabled = !contractState.loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (contractState.loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Confirm $rentalMonths-Month Lease & Request Rental", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // REJECTION DIALOG (Triggered if any defect/scratch/missing box/camera issue detected)
            if (showRejectionDialog) {
                AlertDialog(
                    onDismissRequest = { showRejectionDialog = false },
                    icon = { Icon(Icons.Default.Cancel, contentDescription = null, tint = Danger, modifier = Modifier.size(40.dp)) },
                    title = { Text("❌ Device Not Eligible for Lease", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextDark) },
                    text = {
                        Column {
                            Text(
                                "Hum aapka phone $rentalMonths-month lease par nahi le payenge kyunki aapne bataya ki isme niche di gayi samasya hai:",
                                fontSize = 12.5.sp,
                                color = Color(0xFF475569),
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Danger.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Danger.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    detectedIssues.forEach { issue ->
                                        Row(modifier = Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("• ", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Danger)
                                            Text(issue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Danger)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "PhoneRent sirf 100% original, working aur pristine condition waale smartphones ko hi $rentalMonths-month guaranteed lease payouts ke liye accept karta hai.",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                lineHeight = 15.sp
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = Danger)
                        ) {
                            Text("Got It • Back to Explore", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { showRejectionDialog = false }) {
                            Text("Re-check Answers", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // CONFIRM SUBMISSION DIALOG (Shown after all MCQ checks pass)
            if (showDeliverySuccessDialog) {
                AlertDialog(
                    onDismissRequest = { showDeliverySuccessDialog = false },
                    icon = { Icon(Icons.Default.LocalShipping, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(44.dp)) },
                    title = {
                        Text(
                            if (isOwnerListing) "Confirm Lease & Book Doorstep Pickup"
                            else "Confirm Lease & Book Doorstep Delivery",
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            textAlign = TextAlign.Center
                        )
                    },
                    text = {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Text(
                                if (isOwnerListing) {
                                    "Your $title passed every hardware check you reported. Confirm your $rentalMonths-month lease and our courier partner picks up the phone from your address right away."
                                } else {
                                    "Your $title passed every hardware check you reported. Confirm your $rentalMonths-month lease and doorstep delivery to your address starts right away."
                                },
                                fontSize = 12.sp,
                                color = Color(0xFF475569),
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessBadgeBg,
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("REQUEST SUMMARY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        if (isOwnerListing) "• Doorstep pickup booked automatically on confirmation"
                                        else "• Doorstep delivery booked automatically on confirmation",
                                        fontSize = 11.sp,
                                        color = TextDark
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        if (isOwnerListing) "• ₹${netLenderPayout.toInt()}/month paid to you for $rentalMonths months"
                                        else "• ₹${netLenderPayout.toInt()}/month rent for $rentalMonths months",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkGreenText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                if (isOwnerListing) "PICKUP ADDRESS (WHERE THE PHONE IS)"
                                else "DELIVERY ADDRESS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = deliveryRecipient,
                                onValueChange = { deliveryRecipient = it },
                                label = {
                                    Text(
                                        if (isOwnerListing) "Contact name (hands over the phone)" else "Receiver name",
                                        fontSize = 12.sp
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deliveryPhone,
                                onValueChange = { if (it.length <= 10 && it.all { ch -> ch.isDigit() }) deliveryPhone = it },
                                label = { Text("Contact number", fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deliveryAddress,
                                onValueChange = { deliveryAddress = it; deliveryError = null },
                                label = { Text("Flat / House no, Street", fontSize = 12.sp) },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deliveryLandmark,
                                onValueChange = { deliveryLandmark = it },
                                label = { Text("Landmark (optional)", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = deliveryCity,
                                    onValueChange = { deliveryCity = it },
                                    label = { Text("City", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = deliveryStateName,
                                    onValueChange = { deliveryStateName = it },
                                    label = { Text("State", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deliveryPincode,
                                onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) { deliveryPincode = it; deliveryError = null } },
                                label = { Text("Pincode", fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )

                            deliveryError?.let {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(it, fontSize = 11.sp, color = Danger, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                if (isOwnerListing) "You can edit this address or cancel the pickup anytime from your contract."
                                else "You can edit this address or cancel the delivery anytime from your contract.",
                                fontSize = 10.5.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (!deliveryAddressValid) {
                                    deliveryError = if (isOwnerListing) {
                                        "Enter your pickup address and a valid 6-digit pincode so the courier can collect your phone."
                                    } else {
                                        "Enter your full address and a valid 6-digit pincode to start delivery."
                                    }
                                    return@Button
                                }
                                showDeliverySuccessDialog = false
                                val listingToRent = activeListing
                                if (listingToRent != null) {
                                    contractViewModel.rent(
                                        listingId = listingToRent.id,
                                        startDate = DateUtils.todayApi(),
                                        rentalMonths = rentalMonths,
                                        delivery = DeliveryAddressDto(
                                            recipient = deliveryRecipient.ifBlank { null },
                                            phone = deliveryPhone.ifBlank { null },
                                            address = deliveryAddress,
                                            landmark = deliveryLandmark.ifBlank { null },
                                            city = deliveryCity.ifBlank { null },
                                            state = deliveryStateName.ifBlank { null },
                                            pincode = deliveryPincode
                                        )
                                    )
                                } else {
                                    onBack()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tealPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isOwnerListing) "Confirm & Book Doorstep Pickup →"
                                else "Confirm & Book Doorstep Delivery →",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// Custom Radio Option Question Card Component matching Image 2 exactly
@Composable
private fun RadioQuestionCard(
    title: String,
    subCaption: String,
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subCaption,
            fontSize = 12.sp,
            color = Color(0xFF64748B),
            lineHeight = 16.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { optionText ->
                val isSelected = selectedOption == optionText
                val borderCol = if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                val selectedBg = if (isSelected) Color(0xFFF8FAFC) else Color(0xFFF8FAFC)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = selectedBg,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = borderCol
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(optionText) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(optionText) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Color(0xFF0F172A),
                                unselectedColor = Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = optionText,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color(0xFF0F172A) else Color(0xFF334155)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListingYesNoPill(
    text: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) Color(0xFFF8FAFC) else Color.White,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 5.dp else 1.5.dp,
                        color = if (isSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1),
                        shape = CircleShape
                    )
                    .background(Color.White)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) Color(0xFF0F172A) else Color(0xFF64748B)
            )
        }
    }
}

data class PricingTableRowData(
    val ram: String,
    val storage: String,
    val baseRent: String,
    val ageRent: String,
    val netPayout: String,
    val totalLease: String
)

@Composable
private fun LeasePricingMatrixTable() {
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Official 3-Segment Rent Pricing Matrix", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isExpanded) "Hide Table" else "View Table", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))

                // Table 1: ₹30,000 - ₹40,000
                SegmentPricingTableCard(
                    title = "📊 1. ₹30,000 - ₹40,000 Price Segment",
                    rows = listOf(
                        PricingTableRowData("6/8 GB", "128 GB", "₹1,500", "₹1,050", "₹945", "₹4,725"),
                        PricingTableRowData("8/12 GB", "256 GB", "₹1,850", "₹1,295", "₹1,165", "₹5,825"),
                        PricingTableRowData("12/16 GB", "512 GB", "₹2,250", "₹1,575", "₹1,417", "₹7,085")
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Table 2: ₹40,000 - ₹50,000
                SegmentPricingTableCard(
                    title = "📊 2. ₹40,000 - ₹50,000 Price Segment",
                    rows = listOf(
                        PricingTableRowData("8 GB", "128 GB", "₹2,000", "₹1,400", "₹1,260", "₹6,300"),
                        PricingTableRowData("12 GB", "256 GB", "₹2,350", "₹1,645", "₹1,480", "₹7,400"),
                        PricingTableRowData("16 GB", "512 GB", "₹2,750", "₹1,925", "₹1,732", "₹8,660"),
                        PricingTableRowData("16 GB", "1 TB", "₹3,050", "₹2,135", "₹1,921", "₹9,605")
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Table 3: ₹50,000 - ₹60,000
                SegmentPricingTableCard(
                    title = "📊 3. ₹50,000 - ₹60,000 Price Segment",
                    rows = listOf(
                        PricingTableRowData("8/12 GB", "128 GB", "₹2,500", "₹1,750", "₹1,575", "₹7,875"),
                        PricingTableRowData("12 GB", "256 GB", "₹2,850", "₹1,995", "₹1,795", "₹8,975"),
                        PricingTableRowData("16 GB", "512 GB", "₹3,250", "₹2,275", "₹2,047", "₹10,235"),
                        PricingTableRowData("16 GB", "1 TB", "₹3,550", "₹2,485", "₹2,236", "₹11,180")
                    )
                )
            }
        }
    }
}

@Composable
private fun SegmentPricingTableCard(
    title: String,
    rows: List<PricingTableRowData>
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))

            // Table Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LightBg, RoundedCornerShape(6.dp))
                    .padding(vertical = 4.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("RAM/Stor.", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(1.2f))
                Text("Base", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(0.9f))
                Text("Net/mo", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.weight(1f))
                Text("5-Mo Total", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.weight(1.1f))
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Table Data Rows
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${row.ram} / ${row.storage}", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextDark, modifier = Modifier.weight(1.2f))
                    Text(row.baseRent, fontSize = 10.sp, color = TextMuted, modifier = Modifier.weight(0.9f))
                    Text(row.netPayout, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.weight(1f))
                    Text(row.totalLease, fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = TextDark, modifier = Modifier.weight(1.1f))
                }
                HorizontalDivider(color = BorderLight.copy(alpha = 0.5f), thickness = 0.5.dp)
            }
        }
    }
}
