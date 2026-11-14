package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.util.ShareUtils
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
    val modelSpecConfig = remember(deviceBrand, deviceModel) {
        DemoCatalog.getPhoneSpecsForModel(deviceBrand, deviceModel)
    }

    // Radio Question State Variables (Click-Only Format matching Image 2)
    var ram by remember(modelSpecConfig) { mutableStateOf(modelSpecConfig.ramOptions.firstOrNull() ?: "8 GB") }
    var storage by remember(modelSpecConfig) { mutableStateOf(modelSpecConfig.storageOptions.firstOrNull() ?: "256 GB") }
    var colorVariant by remember(modelSpecConfig) { mutableStateOf(modelSpecConfig.colorOptions.firstOrNull() ?: "Navy Blue") }

    var canReceiveCalls by remember { mutableStateOf("Yes") }
    var isTouchWorking by remember { mutableStateOf("Yes") }
    var isScreenOriginal by remember { mutableStateOf("Yes") }
    var areCamerasWorking by remember { mutableStateOf("Yes") }
    var areButtonsPresent by remember { mutableStateOf("Yes") }
    var scratchesCondition by remember { mutableStateOf("Mint / Zero Scratches") }
    var hasOriginalBox by remember { mutableStateOf("Yes") }
    var hasOriginalCharger by remember { mutableStateOf("Yes") }

    // Legal 5-Month Agreement
    var lockInAgreed by remember { mutableStateOf(false) }
    var lockInError by remember { mutableStateOf<String?>(null) }
    var conditionError by remember { mutableStateOf<String?>(null) }

    // Dynamic Rent Calculation Engine (RAM & Storage Upgrade Matrix)
    val baseRetailPrice = activeListing?.purchase_price ?: demoDevice.retailPrice.takeIf { it > 0 } ?: 45000.0

    val baseTierRent = when {
        baseRetailPrice in 30000.0..<40000.0 -> 1500.0
        baseRetailPrice in 40000.0..<50000.0 -> 2000.0
        baseRetailPrice in 50000.0..60000.0 -> 2500.0
        baseRetailPrice > 0.0 && baseRetailPrice < 30000.0 -> 1000.0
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

    val discountPct = 0.30
    val discountAmount = baseRent * discountPct
    val monthlyRent = baseRent - discountAmount
    val deposit = monthlyRent * 2
    val netLenderPayout = monthlyRent * 0.90
    val total5MonthLeasePayout = netLenderPayout * 5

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
        containerColor = Color.White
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
                text = "Tell us more about your device?",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Please answer a few questions about your device.",
                fontSize = 13.sp,
                color = Color(0xFF64748B)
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

            // 1. RAM Capacity Question (Exact Model-Specific RAM Variants)
            RadioQuestionCard(
                title = "What is the RAM capacity of your device?",
                subCaption = "Select the official RAM variant of your smartphone.",
                options = modelSpecConfig.ramOptions,
                selectedOption = ram,
                onSelect = { ram = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Storage Capacity Question (Exact Model-Specific Storage Variants)
            RadioQuestionCard(
                title = "What is the internal storage capacity?",
                subCaption = "Select the built-in storage size.",
                options = modelSpecConfig.storageOptions,
                selectedOption = storage,
                onSelect = { storage = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Color Variant Question (Exact Model-Specific Colors)
            RadioQuestionCard(
                title = "What color is your device?",
                subCaption = "Select the original factory color of your phone.",
                options = modelSpecConfig.colorOptions,
                selectedOption = colorVariant,
                onSelect = { colorVariant = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Calls Question
            RadioQuestionCard(
                title = "Are you able to make and receive calls?",
                subCaption = "Check your device for cellular network connectivity issues.",
                options = listOf("Yes", "No"),
                selectedOption = canReceiveCalls,
                onSelect = { canReceiveCalls = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 5. Touch Screen Question
            RadioQuestionCard(
                title = "Is your device's touch screen working properly?",
                subCaption = "Check the touch screen functionality of your phone.",
                options = listOf("Yes", "No"),
                selectedOption = isTouchWorking,
                onSelect = { isTouchWorking = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 6. Original Screen Question
            RadioQuestionCard(
                title = "Is your phone's screen original?",
                subCaption = "Pick 'Yes' if screen was never changed or was changed by authorized service center.",
                options = listOf("Yes", "No"),
                selectedOption = isScreenOriginal,
                onSelect = { isScreenOriginal = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 7. Cameras Question
            RadioQuestionCard(
                title = "Are both Front and Back cameras working properly?",
                subCaption = "Check both camera lenses for photo, video clarity & focus.",
                options = listOf("Yes", "No"),
                selectedOption = areCamerasWorking,
                onSelect = { areCamerasWorking = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 8. Buttons Question
            RadioQuestionCard(
                title = "Are all physical power and volume buttons present?",
                subCaption = "Check if all side buttons click and respond normally.",
                options = listOf("Yes", "No"),
                selectedOption = areButtonsPresent,
                onSelect = { areButtonsPresent = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 9. Scratches & Dents Question
            RadioQuestionCard(
                title = "Does your phone have any scratches or dents?",
                subCaption = "Inspect physical chassis and glass condition.",
                options = listOf("Mint / Zero Scratches", "Minor Micro-Scratches", "Visible Dents / Marks"),
                selectedOption = scratchesCondition,
                onSelect = { scratchesCondition = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 10. Original Box Question
            RadioQuestionCard(
                title = "Do you have the original packaging box?",
                subCaption = "Original factory box with matching IMEI label.",
                options = listOf("Yes", "No"),
                selectedOption = hasOriginalBox,
                onSelect = { hasOriginalBox = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 11. Original Charger Question
            RadioQuestionCard(
                title = "Do you have the original charger?",
                subCaption = "Original fast charger and power cable.",
                options = listOf("Yes", "No"),
                selectedOption = hasOriginalCharger,
                onSelect = { hasOriginalCharger = it }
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
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Age Depreciation Discount (30%):", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        Text("-₹${discountAmount.toInt()}/mo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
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
                            Text("5-Month Total Lease", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text("₹${total5MonthLeasePayout.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("₹${deposit.toInt()} Refundable Security Deposit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Official 3-Segment Lease Pricing Matrix Table
            LeasePricingMatrixTable()

            Spacer(modifier = Modifier.height(16.dp))

            // LEGAL 5-MONTH LENDING AGREEMENT FORM
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, if (lockInAgreed) tealDark else (if (lockInError != null) Danger else BorderLight)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("📜 5-MONTH BINDING LEGAL PHONE LENDING AGREEMENT", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "By checking below, you agree to lease $title ($ram RAM, $storage Storage, $colorVariant) for a mandatory 5-month minimum period under the Indian Contract Act. Monthly rent of ₹${monthlyRent.toInt()}/month is guaranteed by the App Owner.",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                lockInAgreed = !lockInAgreed
                                if (lockInAgreed) lockInError = null
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = lockInAgreed,
                            onCheckedChange = {
                                lockInAgreed = it
                                if (it) lockInError = null
                            },
                            colors = CheckboxDefaults.colors(checkedColor = tealDark)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "I digitally sign & accept this 5-Month Legal Lease Agreement *",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (lockInError != null) Danger else TextDark
                        )
                    }
                    if (lockInError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(lockInError!!, fontSize = 11.sp, color = Danger, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 32.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (conditionError != null) {
                Text(conditionError!!, fontSize = 12.sp, color = Danger, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
            }

            contractState.error?.let { err ->
                ErrorBanner(err)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // TEAL / TURQUOISE "CONTINUE →" BUTTON MATCHING IMAGE 2 EXACTLY
            Button(
                onClick = {
                    if (!lockInAgreed) {
                        lockInError = "Please check and accept the 5-month legal agreement."
                        return@Button
                    }
                    if (canReceiveCalls == "No" || isTouchWorking == "No" || isScreenOriginal == "No" || areCamerasWorking == "No" || areButtonsPresent == "No") {
                        conditionError = "All hardware checks (Calls, Touch, Screen, Camera, Buttons) must be working."
                        return@Button
                    }
                    if (activeListing != null) {
                        contractViewModel.rent(activeListing.id, DateUtils.todayApi())
                    } else {
                        onRentRequested("contract-demo-1")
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
                        Text("Continue", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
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
                val tealDark = Color(0xFF0D9488)
                val selectedBg = Color(0xFFF0FDF4)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) selectedBg else Color(0xFFF8FAFC),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) tealDark else Color(0xFFE2E8F0)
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
                                selectedColor = tealDark,
                                unselectedColor = Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = optionText,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) TextDark else Color(0xFF334155)
                        )
                    }
                }
            }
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
    var isExpanded by remember { mutableStateOf(true) }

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
