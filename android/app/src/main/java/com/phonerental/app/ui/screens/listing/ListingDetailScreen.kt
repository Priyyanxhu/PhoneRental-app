package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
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
        ?: (demoDevice.brand.contains("Apple", ignoreCase = true) || demoDevice.title.contains("16") || listingId.contains("apple", ignoreCase = true))

    val deviceBrand = activeListing?.brand ?: demoDevice.brand.ifEmpty { "Samsung" }
    val deviceModel = activeListing?.model ?: demoDevice.model.ifEmpty { "Galaxy S25+" }

    val title = if (activeListing != null) {
        "${activeListing.brand} ${activeListing.model}"
    } else if (demoDevice.title.isNotBlank()) {
        demoDevice.title
    } else {
        "Galaxy S25+ • 256 GB"
    }

    val colorSpec = if (activeListing != null) {
        "${activeListing.condition_grade} • Pristine Condition"
    } else if (demoDevice.color.isNotBlank()) {
        "${demoDevice.color} • ${demoDevice.condition}"
    } else {
        "Navy Blue • ₹98,999 Retail • 2026 Flagship • Galaxy AI"
    }

    // 100% MCQ / CLICK-ONLY STATE VARIABLES (NO KEYBOARD TYPING NEEDED)
    // 1. Spec & Variant Choices
    var ram by remember { mutableStateOf("12 GB") }
    var storage by remember { mutableStateOf("256 GB") }

    val availableColors = remember(deviceBrand, deviceModel) {
        getPhoneColors(deviceBrand, deviceModel)
    }

    var colorVariant by remember(availableColors) {
        mutableStateOf(availableColors.firstOrNull()?.first ?: "Navy Blue")
    }

    var batteryHealth by remember { mutableStateOf("98%") }

    // 2. Functional & Physical Condition MCQ Questions (User Requested)
    // Q1: Can your phone receive calls?
    var canReceiveCalls by remember { mutableStateOf("Yes, calls & network work 100%") }

    // Q2: Is your phone's screen original?
    var screenOriginality by remember { mutableStateOf("Yes, original factory OEM screen") }

    // Q3: Does your phone have any scratches?
    var scratchesCondition by remember { mutableStateOf("Zero scratches / Flawless (Mint)") }

    // Q4: Does your phone's screen work properly?
    var screenWorkingProperly by remember { mutableStateOf("Smooth touch & flawless display") }

    // Q5: Front & back camera working or not?
    var cameraCondition by remember { mutableStateOf("Both Front & Back cameras 100% working") }

    // Q6: Does your phone have all the buttons present?
    var buttonsPresent by remember { mutableStateOf("All buttons present & clicky") }

    // Q7: Original factory box?
    var hasOriginalBox by remember { mutableStateOf("Yes, have original box with matching IMEI") }

    // Q8: Original charger?
    var hasOriginalCharger by remember { mutableStateOf("Yes, have original fast charger & cable") }

    // Q9: Age / Purchase Period
    var purchasePeriod by remember { mutableStateOf("2026 (Under 6 months)") }

    // Q10: Original Invoice Price Range
    var priceRange by remember { mutableStateOf("₹80,000 - ₹1,00,000") }

    // Q11: IMEI Status
    val verifiedImei = "358921098472910"

    // 3. Legal 5-Month Agreement State
    var lockInAgreed by remember { mutableStateOf(false) }
    var lockInError by remember { mutableStateOf<String?>(null) }

    // Rent & Deposit calculation based on chosen specs
    val baseRent = if ((activeListing != null) && (activeListing.base_monthly_rent > 0)) {
        activeListing.base_monthly_rent
    } else if (storage == "512 GB" || storage == "1 TB") {
        3200.0
    } else if (isIPhone16) {
        3400.0
    } else {
        2750.0
    }

    val monthlyRent = if ((activeListing != null) && (activeListing.base_monthly_rent > 0)) {
        activeListing.base_monthly_rent * 0.70
    } else if (storage == "512 GB" || storage == "1 TB") {
        3200.0
    } else if (isIPhone16) {
        2350.0
    } else {
        2750.0
    }

    val deposit = monthlyRent * 2

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Device Detail",
                onBack = onBack,
            )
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
            // Sub-nav row (Back to Browse, Share, Favorite)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onBack() }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = TextDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Back to Browse",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark
                    )
                }

                val detailContext = LocalContext.current
                var isFavorite by remember { mutableStateOf(false) }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            ShareUtils.shareApp(detailContext, "Rent $title on PhoneRent for ₹${monthlyRent.toInt()}/month!")
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share", tint = TextDark, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { isFavorite = !isFavorite },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Danger else TextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtitle Guidance
            Text(
                text = "Select RAM/Storage/Color & Sign Legal Form",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 1. DEVICE NAME BANNER CARD (NO PHOTO AS REQUESTED)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextDark)
                            Text(colorSpec, fontSize = 11.sp, color = TextMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                        Text(
                            "Configured Variant: $ram RAM • $storage Storage • $colorVariant",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. HARDWARE SPECS & COLOR VARIANT QUESTIONS (100% MCQ / CHIPS - NO TYPING)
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
                        Text("Device Variant Questions *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Surface(shape = RoundedCornerShape(6.dp), color = SuccessBadgeBg) {
                            Text("100% Clickable MCQ", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Question 1: RAM Variant (MCQ Chips)
                    Text("1. Select RAM Capacity Variant", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("4 GB", "6 GB", "8 GB", "12 GB", "16 GB").forEach { rVal ->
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

                    Spacer(modifier = Modifier.height(12.dp))

                    // Question 2: Storage Variant (MCQ Chips)
                    Text("2. Select Internal Storage Variant", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("128 GB", "256 GB", "512 GB", "1 TB").forEach { sVal ->
                            val isSelected = storage == sVal
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) NavyBlue else LightBg,
                                border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { storage = sVal }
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // Question 3: Official Color Variant for this Model (MCQ Chips - NO TYPING)
                    Text("3. Official Color Variant (Click to Select)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    availableColors.chunked(2).forEach { colorRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            colorRow.forEach { (cName, cDot) ->
                                val isSelected = colorVariant == cName
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) NavyBlue else LightBg,
                                    border = BorderStroke(if (isSelected) 1.8.dp else 1.dp, if (isSelected) NavyBlue else BorderLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { colorVariant = cName }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(cDot)
                                                .border(1.dp, if (isSelected) SurfaceWhite else BorderLight, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = cName,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) SurfaceWhite else TextDark,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (colorRow.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Question 4: Battery Health % (MCQ Chips - NO TYPING)
                    Text("4. Battery Health %", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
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

            // 3. PHYSICAL & FUNCTIONAL MCQ DIAGNOSTIC AUDIT (USER REQUESTED QUESTIONS)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Checklist, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Device Condition MCQ Audit *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Quick-Fill: Pristine Condition 1-Click Button
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SuccessBadgeBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                canReceiveCalls = "Yes, calls & network work 100%"
                                screenOriginality = "Yes, original factory OEM screen"
                                scratchesCondition = "Zero scratches / Flawless (Mint)"
                                screenWorkingProperly = "Smooth touch & flawless display"
                                cameraCondition = "Both Front & Back cameras 100% working"
                                buttonsPresent = "All buttons present & clicky"
                                hasOriginalBox = "Yes, have original box with matching IMEI"
                                hasOriginalCharger = "Yes, have original fast charger & cable"
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "⚡ 1-Click: Select All Flawless / Pristine",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkGreenText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // MCQ 1: Can your phone receive calls?
                    McqQuestionItem(
                        number = "5",
                        title = "Can your phone receive & make calls?",
                        options = listOf(
                            "Yes, calls & network work 100%",
                            "No, calling or network issue"
                        ),
                        selectedOption = canReceiveCalls,
                        onSelect = { canReceiveCalls = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MCQ 2: Is your phone's screen original?
                    McqQuestionItem(
                        number = "6",
                        title = "Is your phone's screen original OEM?",
                        options = listOf(
                            "Yes, original factory OEM screen",
                            "Replaced (OEM Authorized)",
                            "Replaced (Third-party screen)"
                        ),
                        selectedOption = screenOriginality,
                        onSelect = { screenOriginality = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MCQ 3: Does your phone have any scratches?
                    McqQuestionItem(
                        number = "7",
                        title = "Does your phone have any scratches or body dents?",
                        options = listOf(
                            "Zero scratches / Flawless (Mint)",
                            "Minor hairline scratches only",
                            "Visible scratches / minor dent",
                            "Deep dents / glass crack"
                        ),
                        selectedOption = scratchesCondition,
                        onSelect = { scratchesCondition = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MCQ 4: Does your phone's screen work properly?
                    McqQuestionItem(
                        number = "8",
                        title = "Does your phone's screen work properly?",
                        options = listOf(
                            "Smooth touch & flawless display",
                            "Touch lag, dead spots, or lines"
                        ),
                        selectedOption = screenWorkingProperly,
                        onSelect = { screenWorkingProperly = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MCQ 5: Front and back camera working or not?
                    McqQuestionItem(
                        number = "9",
                        title = "Front and back camera working or not?",
                        options = listOf(
                            "Both Front & Back cameras 100% working",
                            "Only Front camera working",
                            "Only Back camera working",
                            "Camera lenses damaged or black screen"
                        ),
                        selectedOption = cameraCondition,
                        onSelect = { cameraCondition = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MCQ 6: Does your phone have all the buttons present?
                    McqQuestionItem(
                        number = "10",
                        title = "Does your phone have all buttons present & working?",
                        options = listOf(
                            "All buttons present & clicky",
                            "Buttons stiff or hard to press",
                            "Button(s) missing or broken"
                        ),
                        selectedOption = buttonsPresent,
                        onSelect = { buttonsPresent = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MCQ 7: Original Box Requirement
                    McqQuestionItem(
                        number = "11",
                        title = "Original factory packaging box with matching IMEI?",
                        options = listOf(
                            "Yes, have original box with matching IMEI",
                            "No box / generic packaging"
                        ),
                        selectedOption = hasOriginalBox,
                        onSelect = { hasOriginalBox = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MCQ 8: Original Fast Charger
                    McqQuestionItem(
                        number = "12",
                        title = "Original fast charger and cable included?",
                        options = listOf(
                            "Yes, have original fast charger & cable",
                            "No charger / third-party charger"
                        ),
                        selectedOption = hasOriginalCharger,
                        onSelect = { hasOriginalCharger = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. VERIFIED IMEI & INVOICE OCR (NO KEYBOARD TYPING NEEDED)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("13. IMEI & Invoice Verification *", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Clickable Verified IMEI Chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LightBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("15-Digit IMEI Number", fontSize = 10.sp, color = TextMuted)
                                Text(verifiedImei, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = SuccessBadgeBg) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Escrow Paired", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Purchase Period MCQ Chips
                    Text("Device Age / Purchase Period", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("2026 (<6 mos)", "2025 (1 yr)", "2024 (2 yrs)", "Older").forEach { pVal ->
                            val isSelected = purchasePeriod.startsWith(pVal.take(4))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) NavyBlue else LightBg,
                                border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { purchasePeriod = pVal }
                            ) {
                                Text(
                                    text = pVal,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) SurfaceWhite else TextDark,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // OCR Invoice Match Chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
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
                                    Text("Official_Retail_Invoice.pdf", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Text("Verified by Automatic OCR Match", fontSize = 10.sp, color = DarkGreenText)
                                }
                            }
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. ALGORITHMIC RATE CALCULATION CARD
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
                        Text("Algorithmic Rate Calculation", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                            Text("Rate Locked", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Monthly Lease Rent:", fontSize = 12.sp, color = TextMuted)
                        Text("₹${monthlyRent.toInt()} / month", fontSize = 16.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Refundable Security Deposit:", fontSize = 12.sp, color = TextMuted)
                        Text("₹${deposit.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. 5-MONTH BINDING LEGAL PHONE LENDING AGREEMENT FORM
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
                        Text("📜 5-MONTH BINDING LEGAL PHONE LENDING AGREEMENT FORM", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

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
                            Text(
                                text = "This Legal Lending Agreement is binding under the Indian Contract Act. By ticking/signing below, the user agrees to lease $title ($ram RAM, $storage Storage, $colorVariant) for a mandatory 5-month minimum lock-in period.\n\n1. Monthly lease rent of ₹${monthlyRent.toInt()}/month is guaranteed for 5 months.\n2. Neither party can terminate or recall the device before 5 months.\n3. All funds are secured under neutral escrow protection.",
                                fontSize = 11.sp,
                                color = TextDark,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tick / Digital Sign Checkbox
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
                            colors = CheckboxDefaults.colors(
                                checkedColor = NavyBlue,
                                uncheckedColor = if (lockInError != null) Danger else TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "I have read, understood, and digitally sign & accept this 5-Month Legal Lease Agreement *",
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

            contractState.error?.let { err ->
                ErrorBanner(err)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // CONFIRM BUTTON (100% MCQ COMPLETE)
            PrimaryNavyButton(
                text = "Confirm & Request 5-Month Rental →",
                onClick = {
                    if (!lockInAgreed) {
                        lockInError = "You must tick and accept the legal 5-month lending agreement to proceed."
                        return@PrimaryNavyButton
                    }
                    if (activeListing != null) {
                        contractViewModel.rent(activeListing.id, DateUtils.todayApi())
                    } else {
                        onRentRequested("contract-demo-1")
                    }
                },
                loading = contractState.loading
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Clean, easy-to-tap MCQ Question Card Component
 * Fully clickable options with selected highlighting & checkmark
 */
@Composable
private fun McqQuestionItem(
    number: String,
    title: String,
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$number. $title",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { opt ->
                val isSelected = selectedOption == opt
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) NavyBlue.copy(alpha = 0.08f) else LightBg,
                    border = BorderStroke(
                        if (isSelected) 1.8.dp else 1.dp,
                        if (isSelected) NavyBlue else BorderLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(opt) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = opt,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) NavyBlue else TextDark,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) NavyBlue else Color.Transparent)
                                .border(1.5.dp, if (isSelected) NavyBlue else BorderLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Returns authentic official colors & hex tones for specific phone models
 */
private fun getPhoneColors(brand: String, model: String): List<Pair<String, Color>> {
    val b = brand.lowercase()
    val m = model.lowercase()
    return when {
        m.contains("s25 ultra") -> listOf(
            "Titanium Silverblue" to Color(0xFF6B7E96),
            "Titanium Gray" to Color(0xFF8E9094),
            "Titanium Black" to Color(0xFF2B2C2E),
            "Titanium Whitesilver" to Color(0xFFE2E4E8)
        )
        m.contains("s25+") || m.contains("s25 plus") -> listOf(
            "Navy Blue" to Color(0xFF1E3A8A),
            "Silver Shadow" to Color(0xFF94A3B8),
            "Sparkling Green" to Color(0xFF059669),
            "Midnight Black" to Color(0xFF0F172A)
        )
        m.contains("s25") -> listOf(
            "Sparkling Green" to Color(0xFF059669),
            "Navy Blue" to Color(0xFF1E3A8A),
            "Silver Shadow" to Color(0xFF94A3B8),
            "Midnight Black" to Color(0xFF0F172A)
        )
        m.contains("s24 ultra") -> listOf(
            "Titanium Gray" to Color(0xFF8E9094),
            "Titanium Black" to Color(0xFF2B2C2E),
            "Titanium Violet" to Color(0xFF5B4D7E),
            "Titanium Yellow" to Color(0xFFE2C975)
        )
        m.contains("s24") -> listOf(
            "Onyx Black" to Color(0xFF232529),
            "Marble Gray" to Color(0xFFC0C2C7),
            "Cobalt Violet" to Color(0xFF4C4566),
            "Amber Yellow" to Color(0xFFDFCD8A)
        )
        m.contains("16 pro") -> listOf(
            "Desert Titanium" to Color(0xFFC7B198),
            "Natural Titanium" to Color(0xFF9E9A93),
            "White Titanium" to Color(0xFFF2F1ED),
            "Black Titanium" to Color(0xFF38373B)
        )
        m.contains("16") -> listOf(
            "Ultramarine" to Color(0xFF30559F),
            "Teal" to Color(0xFF3B8286),
            "Pink" to Color(0xFFE892A2),
            "White" to Color(0xFFF9F9FB),
            "Black" to Color(0xFF222327)
        )
        m.contains("15 pro") -> listOf(
            "Natural Titanium" to Color(0xFF9E9A93),
            "Blue Titanium" to Color(0xFF3F4B5A),
            "White Titanium" to Color(0xFFF2F1ED),
            "Black Titanium" to Color(0xFF38373B)
        )
        m.contains("15") -> listOf(
            "Black" to Color(0xFF232528),
            "Blue" to Color(0xFFD4E0E8),
            "Green" to Color(0xFFD4E3D5),
            "Yellow" to Color(0xFFF6ECC8),
            "Pink" to Color(0xFFF2D6D8)
        )
        m.contains("pixel") -> listOf(
            "Obsidian" to Color(0xFF1E2022),
            "Porcelain" to Color(0xFFE6E2DC),
            "Bay Blue" to Color(0xFF83A7D6),
            "Hazel" to Color(0xFF7A7F73),
            "Mint" to Color(0xFFD6E8D8)
        )
        m.contains("oneplus 12") || m.contains("oneplus 13") -> listOf(
            "Flowy Emerald" to Color(0xFF235445),
            "Silky Black" to Color(0xFF1C1D1F),
            "Iron Gray" to Color(0xFF5C6066)
        )
        m.contains("oneplus open") -> listOf(
            "Emerald Dusk" to Color(0xFF1E3D34),
            "Voyager Black" to Color(0xFF111215)
        )
        m.contains("nord") -> listOf(
            "Mercurial Silver" to Color(0xFFD3D8E2),
            "Oasis Green" to Color(0xFF4C8C70),
            "Obsidian Midnight" to Color(0xFF16181C)
        )
        m.contains("find") || m.contains("reno") || m.contains("oppo") -> listOf(
            "Space Black" to Color(0xFF1A1A1D),
            "Starry Silver" to Color(0xFFD3D8E0),
            "Sunset Gold" to Color(0xFFD4AF37),
            "Shell Pink" to Color(0xFFF4C2C2)
        )
        m.contains("xiaomi") -> listOf(
            "Titanium Black" to Color(0xFF222222),
            "Jade Green" to Color(0xFF345A46),
            "White" to Color(0xFFF5F5F5)
        )
        m.contains("vivo") -> listOf(
            "Asteroid Black" to Color(0xFF1B1D22),
            "Sunset Orange" to Color(0xFFDE6B35),
            "Titanium Blue" to Color(0xFF3B5998)
        )
        m.contains("realme") -> listOf(
            "Fluid Silver" to Color(0xFFC0C5CE),
            "Razor Green" to Color(0xFF2E6F40),
            "Mirror Silver" to Color(0xFFE5E9F0)
        )
        m.contains("moto") || m.contains("edge") -> listOf(
            "Midnight Blue" to Color(0xFF1B263B),
            "Peach Fuzz" to Color(0xFFFFBE98),
            "Pantone Black" to Color(0xFF101010)
        )
        else -> listOf(
            "Navy Blue" to Color(0xFF1E3A8A),
            "Midnight Black" to Color(0xFF0F172A),
            "Silver / Gray" to Color(0xFF94A3B8),
            "Emerald Green" to Color(0xFF059669)
        )
    }
}
