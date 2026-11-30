package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.CreateListingRequest
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.InvoiceExtractor
import com.phonerental.app.viewmodel.AuthViewModel
import com.phonerental.app.viewmodel.ListingViewModel
import java.io.File
import java.util.Calendar

data class PresetPhoneModel(
    val brand: String,
    val model: String,
    val specs: String,
    val ram: String,
    val storage: String,
    val price: String
)

@Composable
fun CreateListingScreen(
    onCreated: (String) -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: ListingViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val session by authViewModel.session.collectAsState()
    val catalogModels by viewModel.catalog.collectAsState()
    val context = LocalContext.current
    val signerName = session?.fullName?.ifBlank { "Verified Phone Owner" } ?: "Verified Phone Owner"
    val signerUniqueId = session?.uniqueId?.ifBlank { null }
        ?: session?.userId?.let { "PR-USR-${it.take(8).uppercase()}" }
        ?: "PR-USR-VERIFIED"

    // Step state: 1 = Device Specs & Legal 5-Month Agreement, 2 = Physical Condition, Charger/Box & Invoice Upload
    var currentStep by remember { mutableIntStateOf(1) }

    LaunchedEffect(Unit) {
        com.phonerental.app.data.local.DemoCatalog.loadCatalogInBackground(force = true)
        viewModel.searchCatalog("")
    }

    val catalogVersion = com.phonerental.app.data.local.DemoCatalog.catalogVersion

    // Dynamic phone models loaded from backend API (with offline DemoCatalog fallback)
    val availableModels = remember(catalogModels, catalogVersion) {
        if (catalogModels.isNotEmpty()) {
            catalogModels
        } else if (com.phonerental.app.data.local.DemoCatalog.dynamicBrandPhones.isNotEmpty()) {
            com.phonerental.app.data.local.DemoCatalog.dynamicBrandPhones.map { p ->
                val s = com.phonerental.app.data.local.DemoCatalog.getPhoneSpecsForModel(p.brand, p.name)
                com.phonerental.app.data.remote.dto.PhoneModelDto(
                    id = p.id,
                    brand = p.brand,
                    model = p.name,
                    category = "Flagship",
                    basePricePerDay = p.dailyRent,
                    baseMonthlyRent = p.monthlyRent,
                    securityDeposit = p.deposit,
                    imageUrl = p.imageUrl,
                    images = listOf(p.imageUrl),
                    ramOptions = s.ramOptions.ifEmpty { p.ramOptions },
                    storageOptions = s.storageOptions.ifEmpty { p.storageOptions },
                    colorOptions = s.colorOptions.ifEmpty { p.colorOptions },
                    launch_year = 2026
                )
            }
        } else {
            com.phonerental.app.data.local.DemoCatalog.devices.map { d ->
                val s = com.phonerental.app.data.local.DemoCatalog.getPhoneSpecsForModel(d.brand, d.model)
                com.phonerental.app.data.remote.dto.PhoneModelDto(
                    id = d.id,
                    brand = d.brand,
                    model = d.model,
                    category = "Flagship",
                    basePricePerDay = d.rent / 30.0,
                    baseMonthlyRent = d.rent,
                    securityDeposit = d.deposit,
                    imageUrl = com.phonerental.app.data.local.DemoCatalog.getServerImageUrl(d.brand, d.model),
                    images = listOf(com.phonerental.app.data.local.DemoCatalog.getServerImageUrl(d.brand, d.model)),
                    ramOptions = s.ramOptions,
                    storageOptions = s.storageOptions,
                    colorOptions = s.colorOptions,
                    launch_year = d.launchYear
                )
            }
        }
    }

    var isManual by remember { mutableStateOf(false) }
    var selectedBrandFilter by remember { mutableStateOf("All") }
    var modelSearchQuery by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("Apple") }
    var model by remember { mutableStateOf("iPhone 16 Pro") }
    var specs by remember { mutableStateOf("128 GB • Natural Titanium") }
    var ram by remember { mutableStateOf("8 GB") }
    var storage by remember { mutableStateOf("128 GB") }
    var colorVariant by remember { mutableStateOf("Natural Titanium") }

    // Selected phone model from dynamic catalog
    val selectedPhone = remember(availableModels, brand, model, catalogVersion) {
        availableModels.find {
            it.brand.equals(brand, ignoreCase = true) &&
                (it.model.equals(model, ignoreCase = true) ||
                 com.phonerental.app.data.local.DemoCatalog.normalizeKey(it.model) == com.phonerental.app.data.local.DemoCatalog.normalizeKey(model) ||
                 com.phonerental.app.data.local.DemoCatalog.normalizeKey(it.model).contains(com.phonerental.app.data.local.DemoCatalog.normalizeKey(model)) ||
                 com.phonerental.app.data.local.DemoCatalog.normalizeKey(model).contains(com.phonerental.app.data.local.DemoCatalog.normalizeKey(it.model)))
        } ?: availableModels.firstOrNull()
    }

    // Dynamic Questions for RAM, Storage, and Color configured in Admin Panel
    val currentRamOptions = remember(selectedPhone, brand, model, catalogVersion) {
        selectedPhone?.ramOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
            ?: com.phonerental.app.data.local.DemoCatalog.getPhoneSpecsForModel(brand, model).ramOptions
    }

    val currentStorageOptions = remember(selectedPhone, brand, model, catalogVersion) {
        selectedPhone?.storageOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
            ?: com.phonerental.app.data.local.DemoCatalog.getPhoneSpecsForModel(brand, model).storageOptions
    }

    val currentColorOptions = remember(selectedPhone, brand, model, catalogVersion) {
        selectedPhone?.colorOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
            ?: com.phonerental.app.data.local.DemoCatalog.getPhoneSpecsForModel(brand, model).colorOptions
    }

    LaunchedEffect(currentRamOptions) {
        if (ram !in currentRamOptions) {
            ram = currentRamOptions.firstOrNull() ?: "8 GB"
        }
    }
    LaunchedEffect(currentStorageOptions) {
        if (storage !in currentStorageOptions) {
            storage = currentStorageOptions.firstOrNull() ?: "128 GB"
            specs = "$storage • $colorVariant"
        }
    }
    LaunchedEffect(currentColorOptions) {
        if (colorVariant !in currentColorOptions) {
            colorVariant = currentColorOptions.firstOrNull() ?: "Default Color"
            specs = "$storage • $colorVariant"
        }
    }

    var batteryHealth by remember { mutableStateOf("") }
    var purchaseDate by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var cosmeticState by remember { mutableStateOf("") }
    var imei by remember { mutableStateOf("") }
    var rentalMonths by remember { mutableStateOf(5) }
    var agreedMonths by remember { mutableStateOf<Int?>(null) }
    val lockInAgreed = agreedMonths == rentalMonths
    var invoiceFile by remember { mutableStateOf<File?>(null) }
    var extractionMessage by remember { mutableStateOf<String?>(null) }

    val invoiceGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val ext = if (mime.contains("pdf", ignoreCase = true)) "pdf" else "jpg"
                val file = File(context.cacheDir, "invoice_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                if (file.exists() && file.length() > 0) {
                    invoiceFile = file
                    extractionMessage = if (ext == "pdf") "Invoice PDF ready for upload." else null
                } else {
                    extractionMessage = "Could not read selected invoice file."
                }
            } catch (e: Exception) {
                extractionMessage = "Failed to load invoice: ${e.message}"
            }
        }
    }
    var lockInError by remember { mutableStateOf<String?>(null) }

    // Accessories & Verification
    var hasOriginalBox by remember { mutableStateOf(false) }
    var hasOriginalCharger by remember { mutableStateOf(false) }
    var accessoriesError by remember { mutableStateOf<String?>(null) }

    // Physical & Functional Condition Checkpoints
    var condScreenIntact by remember { mutableStateOf(false) }
    var condHardwareWorking by remember { mutableStateOf(false) }
    var condUnlockedNoEmi by remember { mutableStateOf(false) }
    var conditionCheckError by remember { mutableStateOf<String?>(null) }

    // All blocking issues collected at once so the user can fix everything
    // in a single pass instead of resubmitting after each individual error.
    var validationIssues by remember { mutableStateOf<List<String>>(emptyList()) }

    val phoneAgeMonths = remember(purchaseDate) {
        try {
            val parts = purchaseDate.trim().split("-")
            val pYear = parts[0].toInt()
            val pMonth = parts[1].toInt()
            val now = Calendar.getInstance()
            val cYear = now[Calendar.YEAR]
            val cMonth = now[Calendar.MONTH] + 1
            val months = ((cYear - pYear) * 12) + (cMonth - pMonth)
            if (months < 0) 1 else months
        } catch (_: Exception) {
            2
        }
    }
    val isAgeEligible = phoneAgeMonths <= 6

    val priceVal = purchasePrice.toDoubleOrNull() ?: 0.0
    val autoTieredRent = when {
        priceVal <= 0.0 -> 0.0
        priceVal in 30000.0..<40000.0 -> 1500.0
        priceVal in 40000.0..<50000.0 -> 2000.0
        priceVal in 50000.0..60000.0 -> 2500.0
        priceVal > 60000.0 -> 3000.0
        else -> 1000.0
    }
    var userCustomRent by remember { mutableStateOf<String?>(null) }
    var baseRentInput by remember(priceVal) { mutableStateOf(autoTieredRent.toInt().toString()) }
    val baseRentVal = userCustomRent?.toDoubleOrNull() ?: baseRentInput.toDoubleOrNull() ?: autoTieredRent
    val hasPrice = priceVal > 0.0

    // Mirrors backend rule: 30% discount applies only when the phone is > 8 months old.
    val ageDiscountApplied = phoneAgeMonths > 8
    val discountPercent = if (ageDiscountApplied) 0.30 else 0.0
    val discountAmount = baseRentVal * discountPercent
    val calculatedRenterRent = baseRentVal - discountAmount
    val netPayout = calculatedRenterRent
    val totalLeasePayout = netPayout * rentalMonths

    LaunchedEffect(state.createdListingId) {
        state.createdListingId?.let { onCreated(it) }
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
                currentRoute = "create_listing"
            ) { route ->
                when (route) {
                    "browse" -> onBack()
                    else -> onNavigate(route)
                }
            }
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Top Lease Payout Guarantee Banner
            Surface(
                color = SuccessBadgeBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = DarkGreenText,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "💰 App Owner Payout Guarantee — 5-Month Lease",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkGreenText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Lease your device to the App Owner. The App Owner transfers monthly lease income directly to your bank account. ZERO fees charged to you!",
                            fontSize = 11.sp,
                            color = TextDark,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Step Indicator Header
            Column {
                Text(
                    text = if (currentStep == 1) "Device Details & Legal Agreement" else "Physical Condition & Verification",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = TextDark
                )
                Text(
                    text = if (currentStep == 1) "Configure RAM/Storage/Color & Sign 5-Month Agreement" else "Report dents, scratches, charger/box, and upload invoice",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            StepProgressBar(
                steps = listOf(
                    "Device & Agreement",
                    "Condition & Proof",
                    "Box Audit"
                ),
                currentStep = currentStep
            )

            Spacer(modifier = Modifier.height(14.dp))

            // PAGE 1: DEVICE VARIANTS & LEGAL 5-MONTH AGREEMENT FORM
            if (currentStep == 1) {
                // 1. Device Name Card (NO PHOTO SHOWN AS REQUESTED)
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Selected Smartphone Model", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Manual Entry", fontSize = 11.sp, color = TextMuted)
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = isManual,
                                    onCheckedChange = { isManual = it },
                                    modifier = Modifier.scale(0.8f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (!isManual) {
                            Text("Filter by Brand:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                            Spacer(modifier = Modifier.height(4.dp))

                            val brandFilters = listOf("All", "Samsung", "Vivo", "POCO", "Xiaomi", "OnePlus", "Apple", "Nothing", "Oppo", "Realme", "Motorola", "iQOO", "Infinix", "Tecno", "Google", "Asus", "Lava")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                brandFilters.forEach { bf ->
                                    val isBSelected = selectedBrandFilter.equals(bf, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isBSelected) NavyBlue else LightBg,
                                        border = BorderStroke(1.dp, if (isBSelected) NavyBlue else BorderLight),
                                        modifier = Modifier.clickable { selectedBrandFilter = bf }
                                    ) {
                                        Text(
                                            text = bf,
                                            fontSize = 11.sp,
                                            fontWeight = if (isBSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isBSelected) SurfaceWhite else TextDark,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = modelSearchQuery,
                                onValueChange = { modelSearchQuery = it },
                                placeholder = { Text("Search model (e.g. A27, 11Pro, S2, F6)...", fontSize = 11.5.sp, color = TextMuted) },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp)) },
                                trailingIcon = {
                                    if (modelSearchQuery.isNotBlank()) {
                                        IconButton(onClick = { modelSearchQuery = "" }, modifier = Modifier.size(20.dp)) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NavyBlue,
                                    unfocusedBorderColor = BorderLight
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Select Phone Model (${availableModels.size} available in live catalog):", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                            Spacer(modifier = Modifier.height(6.dp))

                            // Model name text chips dynamically loaded from catalog
                            val displayModels = remember(availableModels, selectedBrandFilter, modelSearchQuery) {
                                var list = availableModels
                                if (selectedBrandFilter != "All") {
                                    val bf = selectedBrandFilter.trim().lowercase()
                                    list = list.filter {
                                        val b = it.brand.trim().lowercase()
                                        b == bf || b.contains(bf) || bf.contains(b)
                                    }
                                }
                                if (modelSearchQuery.isNotBlank()) {
                                    val q = modelSearchQuery.trim().lowercase()
                                    list = list.filter {
                                        it.model.lowercase().contains(q) || it.brand.lowercase().contains(q)
                                    }
                                }
                                list
                            }

                            if (displayModels.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No matching phone models found in catalog", fontSize = 12.sp, color = TextMuted)
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    displayModels.take(20).chunked(2).forEach { rowModels ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowModels.forEach { p ->
                                                val isSelected = brand.equals(p.brand, ignoreCase = true) && model.equals(p.model, ignoreCase = true)
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isSelected) NavyBlue else LightBg,
                                                    border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable {
                                                            brand = p.brand
                                                            model = p.model
                                                            val pRent = p.baseMonthlyRent ?: ((p.basePricePerDay ?: 100.0) * 30.0)
                                                            purchasePrice = (pRent * 15.0).toInt().toString()
                                                        }
                                                ) {
                                                    val dispName = if (p.model.startsWith(p.brand, ignoreCase = true)) p.model else "${p.brand} ${p.model}"
                                                    Text(
                                                        text = dispName,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) SurfaceWhite else TextDark,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 10.dp, horizontal = 4.dp)
                                                    )
                                                }
                                            }
                                            if (rowModels.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                    if (displayModels.size > 20) {
                                        Text(
                                            "+${displayModels.size - 20} more models available. Use search above to narrow down.",
                                            fontSize = 10.5.sp,
                                            color = TextMuted,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Selected Model Name Banner (NO PHOTO)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftBluePill,
                                border = BorderStroke(1.dp, NavyBlue.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("$brand $model", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
                                            Text(specs, fontSize = 11.sp, color = TextMuted)
                                        }
                                        Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                                            Text("✓ Model Selected", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                            }
                        } else {
                            LabeledField("Brand", brand, { brand = it }, placeholder = "e.g. Apple")
                            Spacer(modifier = Modifier.height(8.dp))
                            LabeledField("Model", model, { model = it }, placeholder = "e.g. iPhone 15 Pro")
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = BorderLight)
                        Spacer(modifier = Modifier.height(12.dp))

                        // Variant Questions: RAM, Storage, Color & Battery
                        Text("Device Variant Questions *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(modifier = Modifier.height(6.dp))

                        // RAM Variant Question
                        Text("1. Select RAM Capacity Variant", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentRamOptions.forEach { rVal ->
                                val isSelected = ram == rVal
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) NavyBlue else LightBg,
                                    border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { ram = rVal }
                                ) {
                                    Text(
                                        text = rVal,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) SurfaceWhite else TextDark,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Storage Variant Question
                        Text("2. Select Internal Storage Variant", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentStorageOptions.forEach { sVal ->
                                val isSelected = storage == sVal
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) NavyBlue else LightBg,
                                    border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            storage = sVal
                                            specs = "$sVal • $colorVariant"
                                        }
                                ) {
                                    Text(
                                        text = sVal,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) SurfaceWhite else TextDark,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Color Variant Question (Official Color Chips from Admin Config)
                        Text("3. Select Color Variant", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        currentColorOptions.chunked(3).forEach { rowColors ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowColors.forEach { cName ->
                                    val isSelected = colorVariant == cName
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) NavyBlue else LightBg,
                                        border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                colorVariant = cName
                                                specs = "$storage • $colorVariant"
                                            }
                                    ) {
                                        Text(
                                            text = cName,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) SurfaceWhite else TextDark,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                                        )
                                    }
                                }
                                repeat(3 - rowColors.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Battery Health % Question (MCQ Chips)
                        Text("4. Battery Health %", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("100%", "98%", "95%", "90%", "85%").forEach { bVal ->
                                val isSelected = batteryHealth == bVal
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) NavyBlue else LightBg,
                                    border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { batteryHealth = bVal }
                                ) {
                                    Text(
                                        text = bVal,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) SurfaceWhite else TextDark,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Monthly Lease Payout Preview
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Monthly Payout Paid to YOU by App Owner", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                            Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                                Text("App Owner Pays You", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (hasPrice) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Net Monthly Lease Payout:", fontSize = 12.sp, color = TextMuted)
                                Text("₹${netPayout.toInt()} / month", fontSize = 18.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                            }
                            Text("Total $rentalMonths-Month Guaranteed Earnings: ₹${totalLeasePayout.toInt()}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        } else {
                            Text(
                                "Enter the invoice price in Step 2 to see your exact monthly payout.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // LEGAL 5-MONTH PHONE LENDING AGREEMENT FORM (TICK / SIGN REQUIRED)
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, if (lockInAgreed) NavyBlue else (if (lockInError != null) Danger else BorderLight)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Gavel, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("📜 $rentalMonths-MONTH BINDING LEGAL PHONE LEASE AGREEMENT", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Legal Document Scrollable Container
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftBluePill,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "LEGAL BINDING CONTRACT TERMS:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlue
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val paymentTerm = if (hasPrice) {
                                    "1. The App Owner guarantees monthly lease payments of ₹${netPayout.toInt()}/month directly to the Owner's bank account.\n"
                                } else {
                                    "1. The App Owner guarantees monthly lease payments for the term once the invoice price is confirmed.\n"
                                }
                                Text(
                                    text = "This Legal Agreement is entered between $signerName (Unique ID: $signerUniqueId, 'Phone Owner') and PhoneRent. By ticking/digitally signing below, $signerName legally affirms giving their $brand $model ($ram RAM, $storage Storage) on rent voluntarily out of free will for a $rentalMonths-month lock-in period.\n\n$paymentTerm" +
                                        "2. The Phone Owner ($signerName) confirms full ownership with zero coercive pressure and cannot withdraw before the lock-in term ends.\n" +
                                        "3. The device must remain in declared condition; undisclosed damage may void payouts.\n" +
                                        "4. After the $rentalMonths-month term ends, PhoneRent returns the smartphone to the registered pickup address.\n" +
                                        "5. Disputes are resolved via the in-app support desk.",
                                    fontSize = 11.sp,
                                    color = TextDark,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Legal Tick / Sign Checkbox
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    agreedMonths = if (lockInAgreed) null else rentalMonths
                                    if (agreedMonths != null) lockInError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = lockInAgreed,
                                onCheckedChange = {
                                    agreedMonths = if (it) rentalMonths else null
                                    if (it) lockInError = null
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = NavyBlue,
                                    uncheckedColor = if (lockInError != null) Danger else TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "I, $signerName ($signerUniqueId), voluntarily and legally accept this $rentalMonths-Month Phone Lending Agreement *",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lockInError != null) Danger else TextDark,
                                lineHeight = 15.sp
                            )
                        }

                        if (lockInError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = lockInError!!,
                                fontSize = 11.sp,
                                color = Danger,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 36.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Continue to Step 2 Button
                PrimaryNavyButton(
                    text = "Continue to Physical Condition & Proof →",
                    onClick = {
                        if (!lockInAgreed) {
                            lockInError = "You must tick and accept the legal $rentalMonths-month lending agreement to proceed."
                            return@PrimaryNavyButton
                        }
                        currentStep = 2
                    }
                )
            } else {
                // PAGE 2: PHYSICAL CONDITION (DENTS, SCRATCHES, CHARGER/BOX, INVOICE & IMEI)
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

                Spacer(modifier = Modifier.height(8.dp))

                // 1. Physical Cosmetic & Body Condition (Dents & Scratches Audit)
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (conditionCheckError != null) Danger else BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Diamond, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Physical Condition & Body Audit *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            Text("Grade Assessment", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Are there any dents or scratches on chassis or glass?", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Mint / Zero Scratches", "Minor Scratches", "Visible Dents").forEach { stateName ->
                                val isSelected = cosmeticState == stateName
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) SurfaceWhite else LightBg,
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NavyBlue else BorderLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { cosmeticState = stateName }
                                ) {
                                    Text(
                                        stateName,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) NavyBlue else TextDark,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = BorderLight)
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Confirm Physical Checkpoints *", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (conditionCheckError != null) Danger else TextDark)
                        Spacer(modifier = Modifier.height(6.dp))

                        // Checkpoint 1: Display
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    condScreenIntact = !condScreenIntact
                                    if (condScreenIntact && condHardwareWorking && condUnlockedNoEmi) conditionCheckError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = condScreenIntact,
                                onCheckedChange = {
                                    condScreenIntact = it
                                    if (it && condHardwareWorking && condUnlockedNoEmi) conditionCheckError = null
                                },
                                colors = CheckboxDefaults.colors(checkedColor = NavyBlue)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Display & Glass: Screen intact, zero glass cracks, or dead pixels", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextDark)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Checkpoint 2: Hardware
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    condHardwareWorking = !condHardwareWorking
                                    if (condScreenIntact && condHardwareWorking && condUnlockedNoEmi) conditionCheckError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = condHardwareWorking,
                                onCheckedChange = {
                                    condHardwareWorking = it
                                    if (condScreenIntact && it && condUnlockedNoEmi) conditionCheckError = null
                                },
                                colors = CheckboxDefaults.colors(checkedColor = NavyBlue)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hardware Tests: Touch, Camera, Mic, Speaker, & FaceID 100% working", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextDark)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Checkpoint 3: Locks & EMI
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    condUnlockedNoEmi = !condUnlockedNoEmi
                                    if (condScreenIntact && condHardwareWorking && condUnlockedNoEmi) conditionCheckError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = condUnlockedNoEmi,
                                onCheckedChange = {
                                    condUnlockedNoEmi = it
                                    if (condScreenIntact && condHardwareWorking && it) conditionCheckError = null
                                },
                                colors = CheckboxDefaults.colors(checkedColor = NavyBlue)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock & Finance Status: Device is iCloud / Google FRP unlocked with zero EMI dues", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextDark)
                        }

                        if (conditionCheckError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(conditionCheckError!!, fontSize = 11.sp, color = Danger, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Mandatory Original Charger & Box Verification Card
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (accessoriesError != null) Danger else BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Original Box & Charger Requirement *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (accessoriesError != null) Danger else TextDark)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "PhoneRent requires original factory packaging and charger. Confirm both items below:",
                            fontSize = 11.sp,
                            color = TextMuted,
                            lineHeight = 15.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Box checkbox
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    hasOriginalBox = !hasOriginalBox
                                    if (hasOriginalBox && hasOriginalCharger) accessoriesError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = hasOriginalBox,
                                onCheckedChange = {
                                    hasOriginalBox = it
                                    if (it && hasOriginalCharger) accessoriesError = null
                                },
                                colors = CheckboxDefaults.colors(checkedColor = NavyBlue)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("I have the Original Factory Box (with matching IMEI label) *", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Charger checkbox
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    hasOriginalCharger = !hasOriginalCharger
                                    if (hasOriginalBox && hasOriginalCharger) accessoriesError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = hasOriginalCharger,
                                onCheckedChange = {
                                    hasOriginalCharger = it
                                    if (hasOriginalBox && it) accessoriesError = null
                                },
                                colors = CheckboxDefaults.colors(checkedColor = NavyBlue)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("I have the Original Fast Charger / Charging Cable *", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }

                        if (accessoriesError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(accessoriesError!!, fontSize = 11.sp, color = Danger, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Invoice Billing Upload & IMEI Entry Card
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Badge, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Origination, IMEI & Invoice Proof *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text("15-Digit IMEI Number *", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = imei,
                            onValueChange = { imei = it.filter { c -> c.isDigit() }.take(15) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Purchase Date (YYYY-MM-DD)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = purchaseDate,
                            onValueChange = { purchaseDate = it },
                            trailingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TextMuted) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAgeEligible) SuccessBadgeBg else AlertLight,
                            border = BorderStroke(1.dp, if (isAgeEligible) DarkGreenText.copy(alpha = 0.3f) else AlertDark.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isAgeEligible) Icons.Default.CheckCircle else Icons.Default.Error,
                                    contentDescription = null,
                                    tint = if (isAgeEligible) DarkGreenText else AlertDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isAgeEligible) "✓ Device Age: $phoneAgeMonths Months (Eligible ≤ 6 Months)" else "❌ Ineligible: Phone is $phoneAgeMonths months old.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAgeEligible) DarkGreenText else AlertDark
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Original Invoice Price (₹)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = purchasePrice,
                            onValueChange = { input -> purchasePrice = input.filter { it.isDigit() || it == '.' } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Rental Duration Selection
                        Text("Rental Duration (Months) *", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 6, 9, 12).forEach { m ->
                                val sel = rentalMonths == m
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (sel) NavyBlue else LightBg,
                                    border = BorderStroke(1.dp, if (sel) NavyBlue else BorderLight),
                                    modifier = Modifier.clickable { rentalMonths = m }
                                ) {
                                    Text("$m mo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) SurfaceWhite else TextDark, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                                }
                            }
                        }

                        if (!lockInAgreed) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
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
                                        .padding(8.dp),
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
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AlertDark
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                val f = invoiceFile
                                if (f == null) {
                                    invoiceGalleryLauncher.launch(arrayOf("application/pdf", "image/*"))
                                } else {
                                    InvoiceExtractor.extractFromFile(f) { extracted ->
                                        extracted.imei?.let { imei = it }
                                        extracted.purchaseDate?.let { purchaseDate = it }
                                        extracted.purchasePrice?.let { purchasePrice = it.toInt().toString() }
                                        extractionMessage = "Invoice details extracted. Please verify."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Select/Extract Invoice Details (OCR)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        extractionMessage?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(it, fontSize = 11.sp, color = NavyBlue)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Uploaded Invoice File Card
                        val uploadedInvoice = invoiceFile
                        if (uploadedInvoice != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessBadgeBg,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(uploadedInvoice.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark, maxLines = 1)
                                            Text(
                                                extractionMessage ?: "Tap extract to read invoice details",
                                                fontSize = 10.sp,
                                                color = DarkGreenText
                                            )
                                        }
                                    }
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LightBg,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text("No invoice uploaded yet", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                            Text("Select an invoice image to continue", fontSize = 10.sp, color = TextMuted)
                                        }
                                    }
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                FormValidationSummary(issues = validationIssues)

                if (validationIssues.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                ErrorBanner(state.error)
                InfoBanner(state.message)
                if (state.error != null || state.message != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                PrimaryNavyButton(
                    text = "Submit Phone on $rentalMonths-Month Lease & Proceed to Box Audit",
                    onClick = {
                        val issues = mutableListOf<String>()
                        val price = purchasePrice.toDoubleOrNull()

                        if (!isAgeEligible) {
                            accessoriesError = "Device is $phoneAgeMonths months old. PhoneRent accepts phones purchased within the last 6 months only."
                            issues += "Phone must be purchased within the last 6 months."
                        }
                        if (!condScreenIntact || !condHardwareWorking || !condUnlockedNoEmi) {
                            conditionCheckError = "You must confirm all physical & hardware condition checkpoints."
                            issues += "Confirm every physical & hardware condition checkpoint."
                        }
                        if (!hasOriginalBox || !hasOriginalCharger) {
                            accessoriesError = "Both original factory box and original fast charger are required."
                            issues += "Original factory box and original fast charger are both required."
                        }
                        if (imei.trim().length != 15) {
                            accessoriesError = "Enter the valid 15-digit IMEI (dial *#06# to check)."
                            issues += "Enter the 15-digit IMEI (dial *#06# to check)."
                        }
                        if (price == null || price <= 0) {
                            accessoriesError = "Enter the invoice price from your bill."
                            issues += "Enter the purchase price from your invoice."
                        }
                        if (purchaseDate.trim().length != 10) {
                            accessoriesError = "Enter the purchase date as YYYY-MM-DD."
                            issues += "Enter the purchase date as YYYY-MM-DD."
                        }
                        if (invoiceFile == null) {
                            accessoriesError = "Upload your purchase invoice to continue."
                            issues += "Upload a photo of your purchase invoice."
                        }
                        if (agreedMonths != rentalMonths) {
                            accessoriesError = "Re-accept the $rentalMonths-month lease agreement above."
                            issues += "Re-accept the $rentalMonths-month lease agreement."
                        }

                        validationIssues = issues
                        if (issues.isNotEmpty()) return@PrimaryNavyButton

                        viewModel.submitDeviceWithInvoiceAndAddress(
                            request = CreateListingRequest(
                                brand = brand,
                                model = model,
                                imei = imei.trim(),
                                purchase_date = purchaseDate.trim(),
                                purchase_price = price ?: 0.0,
                                condition_grade = "excellent",
                                base_monthly_rent = baseRentVal,
                                rental_months = rentalMonths,
                                buyout_price = price ?: 0.0,
                                is_manual_entry = isManual,
                                manual_brand = brand,
                                manual_model = model,
                                agreement_accepted = true,
                                agreement_signer_name = signerName
                            ),
                            proofFile = invoiceFile
                        )
                    },
                    loading = state.loading
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StepperWidget() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Step 1: Device
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(SuccessGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("1. Device & Agreement", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
        }

        Box(modifier = Modifier.width(16.dp).height(2.dp).background(NavyBlue))

        // Step 2: Physical Condition & Invoice
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(NavyBlue),
                contentAlignment = Alignment.Center
            ) {
                Text("2", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("2. Condition & Proof", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyBlue)
        }

        Box(modifier = Modifier.width(16.dp).height(2.dp).background(BorderLight))

        // Step 3: Box Audit
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(BorderLight),
                contentAlignment = Alignment.Center
            ) {
                Text("3", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("3. Box Audit", fontSize = 12.sp, color = TextMuted)
        }
    }
}
