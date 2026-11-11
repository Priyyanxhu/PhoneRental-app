package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DemoDevice
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ListingViewModel

@Composable
fun BrowseListingsScreen(
    onListingClick: (String) -> Unit,
    onCreateListing: () -> Unit,
    onMyContracts: () -> Unit,
    onDashboard: () -> Unit,
    onPayments: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onTrackDelivery: () -> Unit = {},
    onPhoneSelection: () -> Unit = {},
    onProfile: () -> Unit = onDashboard,
    viewModel: ListingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All Devices") }

    // Dialog States
    var showRentToCompanyDialog by remember { mutableStateOf(false) }
    var showSellPhoneDialog by remember { mutableStateOf(false) }
    var showRefurbishedInfoDialog by remember { mutableStateOf(false) }
    var showRepairDialog by remember { mutableStateOf(false) }

    // Calculator States
    var calcBrand by remember { mutableStateOf("Apple") }
    var calcModel by remember { mutableStateOf("iPhone 15 Pro") }
    var calcCondition by remember { mutableStateOf("Flawless (Grade A)") }

    LaunchedEffect(Unit) { viewModel.loadListings() }

    val categories =
        listOf("All Devices", "Apple", "Samsung", "Google Pixel", "OnePlus", "Vivo & iQOO", "Oppo & Realme", "Xiaomi & Moto")

    val modelsMap = mapOf(
        "Apple" to listOf("iPhone 16 Pro Max", "iPhone 16 Pro", "iPhone 16 Plus", "iPhone 16", "iPhone 15 Pro"),
        "Samsung" to listOf(
            "Galaxy S25 Ultra",
            "Galaxy S25+",
            "Galaxy S25",
            "Galaxy Z Fold 6",
            "Galaxy Z Flip 6",
            "Galaxy S24 FE"
        ),
        "Google" to listOf("Pixel 9 Pro Fold", "Pixel 9 Pro XL", "Pixel 9 Pro", "Pixel 9", "Pixel 8 Pro"),
        "OnePlus" to listOf("OnePlus Open Apex", "OnePlus 13", "OnePlus 13R", "OnePlus 12"),
        "Vivo & iQOO" to listOf("Vivo X200 Pro", "Vivo X200", "iQOO 13", "iQOO Neo 10 Pro", "Vivo V40 Pro"),
        "Oppo & Realme" to listOf("Oppo Find X8 Pro", "Oppo Find X8", "Realme GT 7 Pro", "Realme GT 6"),
        "Xiaomi & Moto" to listOf("Xiaomi 15 Pro", "Xiaomi 15", "Moto Razr 50 Ultra", "Motorola Edge 50 Ultra", "Motorola Edge 50 Pro", "Asus ROG 9 Pro", "Nothing Phone (2a) Plus")
    )

    // Calculate dynamic payouts based on model and condition
    val (monthlyRentPayout, sellInstantCash) = remember(calcBrand, calcModel, calcCondition) {
        val baseRent = when {
            calcModel.contains("15 Pro", ignoreCase = true) || calcModel.contains(
                "S24 Ultra",
                ignoreCase = true
            ) -> 2850

            calcModel.contains("14 Pro", ignoreCase = true) || calcModel.contains("S23", ignoreCase = true) -> 2450
            calcModel.contains("Pixel 8", ignoreCase = true) || calcModel.contains(
                "OnePlus 12",
                ignoreCase = true
            ) -> 2200

            calcModel.contains("15", ignoreCase = true) || calcModel.contains("S24", ignoreCase = true) -> 2300
            calcModel.contains("16 Pro Max", ignoreCase = true) || calcModel.contains(
                "Z Fold 6",
                ignoreCase = true
            ) -> 3850

            calcModel.contains("S25 Ultra", ignoreCase = true) || calcModel.contains(
                "16 Pro",
                ignoreCase = true
            ) || calcModel.contains("Pixel 9 Pro XL", ignoreCase = true) -> 3250

            calcModel.contains("S25+", ignoreCase = true) || calcModel.contains(
                "Pixel 9 Pro",
                ignoreCase = true
            ) || calcModel.contains("Z Flip 6", ignoreCase = true) || calcModel.contains(
                "X200 Pro",
                ignoreCase = true
            ) -> 2850

            calcModel.contains("OnePlus 13", ignoreCase = true) || calcModel.contains(
                "iPhone 16",
                ignoreCase = true
            ) || calcModel.contains("S25", ignoreCase = true) || calcModel.contains(
                "Pixel 9",
                ignoreCase = true
            ) || calcModel.contains("Xiaomi 15", ignoreCase = true) -> 2350

            calcModel.contains("GT 7 Pro", ignoreCase = true) || calcModel.contains(
                "iQOO 13",
                ignoreCase = true
            ) || calcModel.contains("S24 FE", ignoreCase = true) || calcModel.contains(
                "15 Pro",
                ignoreCase = true
            ) -> 1950

            calcModel.contains("13R", ignoreCase = true) -> 1650
            calcModel.contains("Nothing", ignoreCase = true) -> 1450
            else -> 1950
        }
        val conditionMultiplier = when {
            calcCondition.startsWith("Flawless") -> 1.0
            calcCondition.startsWith("Good") -> 0.88
            else -> 0.75
        }
        val rent = (baseRent * conditionMultiplier).toInt()
        val sellCash = (rent * 18.5).toInt()
        Pair(rent, sellCash)
    }

    // Filtered device catalog dynamically responding to user's search and category
    val displayDevices = remember(searchQuery, selectedCategory, state.listings) {
        val baseList = if (state.listings.isNotEmpty()) {
            state.listings.map { listing ->
                val monthlyRent = if (listing.base_monthly_rent > 0) listing.base_monthly_rent * 0.70 else 2450.0
                DemoDevice(
                    id = listing.id,
                    title = "${listing.brand} ${listing.model}",
                    brand = listing.brand,
                    model = listing.model,
                    color = "Factory Unlocked",
                    condition = "Grade A • ${listing.condition_grade.replaceFirstChar { it.uppercase() }}",
                    lender = "PhoneRent Verified",
                    rating = "4.9",
                    rentalsCount = "Verified",
                    distance = "Bandra (1.8 km)",
                    rent = monthlyRent,
                    originalRent = listing.base_monthly_rent,
                    discount = "30% Auto-Discount",
                    deposit = (monthlyRent * 2),
                    audit = "AUDIT #${listing.id.takeLast(4).uppercase()}",
                    imageUrl = listing.box_photo_url ?: DemoCatalog.getPhonePhoto(listing.brand, listing.model),
                    galleryPhotos = listOf(
                        listing.box_photo_url ?: DemoCatalog.getPhonePhoto(listing.brand, listing.model),
                        "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop"
                    )
                )
            }
        } else {
            DemoCatalog.devices
        }

        baseList.filter { device ->
            val matchesCategory = when (selectedCategory) {
                "All Devices" -> true
                "Apple" -> device.title.contains("iPhone", ignoreCase = true) || device.title.contains(
                    "Apple",
                    ignoreCase = true
                ) || device.brand.contains("Apple", ignoreCase = true)

                "Samsung" -> device.title.contains("Galaxy", ignoreCase = true) || device.title.contains(
                    "Samsung",
                    ignoreCase = true
                ) || device.brand.contains("Samsung", ignoreCase = true)

                "Google Pixel" -> device.title.contains("Pixel", ignoreCase = true) || device.title.contains(
                    "Google",
                    ignoreCase = true
                ) || device.brand.contains("Google", ignoreCase = true)

                "OnePlus" -> device.title.contains("OnePlus", ignoreCase = true) || device.title.contains(
                    "Nord",
                    ignoreCase = true
                ) || device.brand.contains("OnePlus", ignoreCase = true)

                "Vivo & iQOO" -> device.title.contains("Vivo", ignoreCase = true) || device.title.contains(
                    "iQOO",
                    ignoreCase = true
                ) || device.brand.contains("Vivo", ignoreCase = true) || device.brand.contains(
                    "iQOO",
                    ignoreCase = true
                )

                "Oppo & Realme" -> device.title.contains("Oppo", ignoreCase = true) || device.title.contains(
                    "Realme",
                    ignoreCase = true
                ) || device.brand.contains("Oppo", ignoreCase = true) || device.brand.contains("Realme", ignoreCase = true)

                "Xiaomi & Moto", "Xiaomi & Others" -> device.title.contains(
                    "Xiaomi",
                    ignoreCase = true
                ) || device.title.contains("Realme", ignoreCase = true) || device.title.contains(
                    "Moto",
                    ignoreCase = true
                ) || device.title.contains("Motorola", ignoreCase = true) || device.title.contains(
                    "ROG",
                    ignoreCase = true
                ) || device.title.contains("Nothing", ignoreCase = true) || device.brand.contains(
                    "Xiaomi",
                    ignoreCase = true
                ) || device.brand.contains("Realme", ignoreCase = true) || device.brand.contains(
                    "Motorola",
                    ignoreCase = true
                ) || device.brand.contains("Asus", ignoreCase = true) || device.brand.contains("Nothing", ignoreCase = true)

                else -> true
            }

            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                    device.title.lowercase().contains(q) ||
                    device.brand.lowercase().contains(q) ||
                    device.model.lowercase().contains(q) ||
                    device.color.lowercase().contains(q) ||
                    device.condition.lowercase().contains(q) ||
                    device.lender.lowercase().contains(q) ||
                    device.audit.lowercase().contains(q)

            matchesCategory && matchesSearch
        }
    }

    Scaffold(
        topBar = {
            PhoneRentTopBar(
                location = "Mumbai, IN",
                onNotificationClick = onNotifications,
                onProfileClick = onProfile
            )
        },
        bottomBar = {
            PhoneRentBottomNav(
                currentRoute = "browse",
                onNavigate = { route ->
                    when (route) {
                        "browse" -> {}
                        "create_listing" -> onCreateListing()
                        "my_contracts" -> onMyContracts()
                        "payments" -> onPayments()
                        "profile" -> onProfile()
                        "dashboard" -> onDashboard()
                    }
                }
            )
        },
        containerColor = LightBg
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Structured Search & Filter Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search iPhone, Samsung Galaxy, Pixel...",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextDark
                    ),
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = NavyBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .height(18.dp)
                                        .width(1.dp)
                                        .background(BorderLight)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                            }
                            IconButton(
                                onClick = { },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "Filter",
                                    tint = NavyBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    singleLine = true,
                    maxLines = 1,
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = NavyBlue,
                        unfocusedBorderColor = BorderLight
                    )
                )
            }

            // 2. CASHIFY 4-SERVICE QUICK HUB
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cashify Services",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "100% Escrow Protected",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SuccessGreen
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 0. Guided Multi-Step Phone Selection Wizard
                        CashifyServicePill(
                            title = "Phone",
                            subtitle = "Brand → Series → Specs",
                            badge = "STEP-BY-STEP",
                            icon = Icons.Outlined.Devices,
                            isHighlighted = true,
                            onClick = { onPhoneSelection() }
                        )

                        // 1. Give Phone on Rent to Company (Primary Star Feature)
                        CashifyServicePill(
                            title = "Rent Phone to Us",
                            subtitle = "Earn ₹2,850/mo",
                            badge = "POPULAR",
                            icon = Icons.Outlined.AccountBalanceWallet,
                            isHighlighted = true,
                            onClick = { showRentToCompanyDialog = true }
                        )

                        // 2. Sell Old Phone
                        CashifyServicePill(
                            title = "Sell Old Phone",
                            subtitle = "Instant Bank Cash",
                            badge = "BEST PRICE",
                            icon = Icons.Outlined.CurrencyRupee,
                            isHighlighted = false,
                            onClick = { showSellPhoneDialog = true }
                        )

                        // 3. Buy Refurbished
                        CashifyServicePill(
                            title = "Buy Refurbished",
                            subtitle = "32-Point Inspected",
                            badge = "6M WARRANTY",
                            icon = Icons.Outlined.PhoneAndroid,
                            isHighlighted = false,
                            onClick = { showRefurbishedInfoDialog = true }
                        )

                        // 4. Doorstep Repair
                        CashifyServicePill(
                            title = "Phone Repair",
                            subtitle = "Doorstep Service",
                            badge = "GENUINE",
                            icon = Icons.Outlined.Build,
                            isHighlighted = false,
                            onClick = { showRepairDialog = true }
                        )

                        // 5. Track Courier / Delhivery Express
                        CashifyServicePill(
                            title = "Track Delivery",
                            subtitle = "Delhivery Courier",
                            badge = "LIVE AWB",
                            icon = Icons.Outlined.LocalShipping,
                            isHighlighted = false,
                            onClick = { onTrackDelivery() }
                        )
                    }
                }
            }

            // 3. INTERACTIVE "RENT TO COMPANY VS SELL" VALUATION CALCULATOR
            item {
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BorderLight),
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
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(SoftBluePill),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = SoftBlueText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Earnings & Valuation Calculator",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    Text(
                                        "Rent your phone to us or sell for instant cash",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Brand Selector
                        Text("1. Select Brand", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Apple",
                                "Samsung",
                                "Google",
                                "OnePlus",
                                "Vivo & iQOO",
                                "Oppo & Realme",
                                "Xiaomi & Moto"
                            ).forEach { brand ->
                                val selected = calcBrand == brand
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) NavyBlue else SoftBluePill,
                                    border = BorderStroke(1.dp, if (selected) NavyBlue else BorderLight),
                                    modifier = Modifier.clickable {
                                        calcBrand = brand
                                        calcModel = modelsMap[brand]?.firstOrNull() ?: "Standard"
                                    }
                                ) {
                                    Text(
                                        brand,
                                        color = if (selected) SurfaceWhite else TextDark,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Model Selector
                            Text(
                                "2. Select Model",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (modelsMap[calcBrand] ?: emptyList()).forEach { model ->
                                    val selected = calcModel == model
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) SoftBlueText else SurfaceWhite,
                                        border = BorderStroke(1.dp, if (selected) SoftBlueText else BorderLight),
                                        modifier = Modifier.clickable { calcModel = model }
                                    ) {
                                        Text(
                                            model,
                                            color = if (selected) SurfaceWhite else TextDark,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Condition Selector
                            Text(
                                "3. Phone Condition",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Flawless (Grade A)", "Good (Minor wear)", "Fair").forEach { condition ->
                                    val selected = calcCondition == condition
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) NavyDark else SurfaceWhite,
                                        border = BorderStroke(1.dp, if (selected) NavyDark else BorderLight),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { calcCondition = condition }
                                    ) {
                                        Text(
                                            condition.substringBefore(" ("),
                                            color = if (selected) SurfaceWhite else TextDark,
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = BorderLight, thickness = 1.dp)
                            Spacer(modifier = Modifier.height(14.dp))

                            // Comparison Results (Rent to Us vs Sell Cash)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // OPTION A: Rent to Company (Passive Income)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SuccessBadgeBg,
                                    border = BorderStroke(1.5.dp, SuccessGreen),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showRentToCompanyDialog = true }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "RENT TO US",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                color = DarkGreenText
                                            )
                                            Surface(
                                                color = DarkGreenPill,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    "RECOMMENDED",
                                                    fontSize = 7.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SurfaceWhite,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "₹$monthlyRentPayout",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Black,
                                            color = DarkGreenText
                                        )
                                        Text("/ month passive income", fontSize = 10.sp, color = DarkGreenText)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "₹${monthlyRentPayout * 12}/yr • Keep device",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextDark
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { showRentToCompanyDialog = true },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                        ) {
                                            Text(
                                                "Rent to Us",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SurfaceWhite
                                            )
                                        }
                                    }
                                }

                                // OPTION B: Sell Phone (Instant Cash)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SoftBluePill,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showSellPhoneDialog = true }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            "SELL OLD PHONE",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = SoftBlueText
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "₹$sellInstantCash",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Black,
                                            color = NavyBlue
                                        )
                                        Text("instant cash payout", fontSize = 10.sp, color = TextMuted)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "One-time UPI bank credit",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextDark
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { showSellPhoneDialog = true },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                        ) {
                                            Text(
                                                "Sell Phone",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SurfaceWhite
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

            // 4. Category Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val isSelected = category == selectedCategory
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) NavyBlue else SurfaceWhite,
                                border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                                modifier = Modifier.clickable { selectedCategory = category }
                            ) {
                                Text(
                                    category,
                                    color = if (isSelected) SurfaceWhite else TextDark,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 5. Section Title: Clean Header without "10 near you" or "sort low deposit"
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (searchQuery.isNotEmpty()) "Search Results" else "Available Refurbished & Rentals",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }
                }

                // 6. Device Listings or Empty State
                if (state.loading && state.listings.isEmpty()) {
                    item { LoadingBox() }
                } else if (displayDevices.isEmpty()) {
                    item {
                        Surface(
                            color = SurfaceWhite,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(SoftBluePill),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.SearchOff,
                                        contentDescription = null,
                                        tint = NavyBlue,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    "No devices found",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    if (searchQuery.isNotEmpty())
                                        "No smartphones match \"$searchQuery\". Try checking for typos or searching by brand."
                                    else
                                        "No devices available under \"$selectedCategory\".",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategory = "All Devices"
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NavyBlue,
                                        contentColor = SurfaceWhite
                                    )
                                ) {
                                    Text("Clear Search & Filters", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(displayDevices) { device ->
                        StitchListingCard(
                            title = device.title,
                            colorSpec = device.color,
                            conditionBadge = device.condition,
                            lenderName = device.lender,
                            lenderRating = device.rating,
                            rentalsCount = device.rentalsCount,
                            distance = device.distance,
                            monthlyRent = device.rent,
                            originalRent = device.originalRent,
                            discountTag = device.discount,
                            deposit = device.deposit,
                            auditTag = device.audit,
                            imageUrl = device.imageUrl,
                            onClick = { onListingClick(device.id) }
                        )
                    }
                }
            }
        }

        // DIALOG 1: GIVE PHONE ON RENT TO COMPANY / OWNER
        if (showRentToCompanyDialog) {
            LeaseToCompanyDialog(
                phoneTitle = "$calcBrand $calcModel",
                condition = calcCondition,
                monthlyPayout = monthlyRentPayout,
                onDismiss = { showRentToCompanyDialog = false }
            )
        }

        // DIALOG 2: SELL OLD PHONE
        if (showSellPhoneDialog) {
            SellPhoneDialog(
                phoneTitle = "$calcBrand $calcModel",
                instantCash = sellInstantCash,
                onDismiss = { showSellPhoneDialog = false }
            )
        }

        // DIALOG 3: REFURBISHED INFO
        if (showRefurbishedInfoDialog) {
            RefurbishedInfoDialog(
                onDismiss = { showRefurbishedInfoDialog = false },
                onExploreCatalog = {
                    showRefurbishedInfoDialog = false
                    selectedCategory = "All Devices"
                }
            )
        }

        // DIALOG 4: DOORSTEP REPAIR
        if (showRepairDialog) {
            RepairServiceDialog(
                onDismiss = { showRepairDialog = false }
            )
        }
    }

    // CASHIFY SERVICE PILL COMPONENT
    @Composable
    fun CashifyServicePill(
        title: String,
        subtitle: String,
        badge: String,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        isHighlighted: Boolean,
        onClick: () -> Unit
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isHighlighted) SuccessBadgeBg else SurfaceWhite,
            border = BorderStroke(1.dp, if (isHighlighted) SuccessGreen else BorderLight),
            shadowElevation = 1.dp,
            modifier = Modifier
                .width(148.dp)
                .clickable(onClick = onClick)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isHighlighted) SuccessLight else SoftBluePill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (isHighlighted) DarkGreenText else SoftBlueText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isHighlighted) SuccessGreen else NavyBlue
                    ) {
                        Text(
                            badge,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = SurfaceWhite,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isHighlighted) DarkGreenText else TextMuted,
                    maxLines = 1
                )
            }
        }
    }

    // DIALOG: LEASE PHONE TO COMPANY / OWNER
    @Composable
    fun LeaseToCompanyDialog(
        phoneTitle: String,
        condition: String,
        monthlyPayout: Int,
        onDismiss: () -> Unit
    ) {
        var upiId by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var pincode by remember { mutableStateOf("400050") }
        var agreedToEscrow by remember { mutableStateOf(true) }
        var isSubmitted by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (!isSubmitted) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Rent Phone to Us",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    "Platform-guaranteed monthly passive income",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Selected Phone & Earnings Summary
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SuccessBadgeBg,
                            border = BorderStroke(1.dp, SuccessGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(phoneTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Text("Condition: $condition", fontSize = 11.sp, color = DarkGreenText)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        "₹$monthlyPayout",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        color = DarkGreenText
                                    )
                                    Text(
                                        " / month guaranteed payout",
                                        fontSize = 11.sp,
                                        color = DarkGreenText,
                                        modifier = Modifier.padding(bottom = 3.dp, start = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // UPI ID Input
                        Text(
                            "UPI ID or Bank Account for Monthly Payout",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            placeholder = { Text("e.g. name@okhdfcbank", fontSize = 12.sp, color = TextSubtle) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Doorstep Pickup Address
                        Text(
                            "Doorstep Handover Address",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            placeholder = {
                                Text(
                                    "Flat / House No, Street, Landmark",
                                    fontSize = 12.sp,
                                    color = TextSubtle
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Pincode & City
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pincode", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = pincode,
                                    onValueChange = { pincode = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("City", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = "Mumbai",
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Escrow Guarantee Pill
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftBluePill,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = SoftBlueText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Protected by ICICI Custodial Escrow. Retain 100% phone ownership with loss & theft insurance.",
                                    fontSize = 11.sp,
                                    color = SoftBlueText,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { isSubmitted = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                "Confirm Handover & Start Lease",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceWhite
                            )
                        }
                    } else {
                        // Success View
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(SuccessBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Lease Confirmed!",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Contract #PL-LEASE-8921 generated.\nOur certified technician will arrive for doorstep inspection and handover. Your ₹$monthlyPayout/mo payout begins upon verification.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Text("Done", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                            }
                        }
                    }
                }
            }
        }
    }

    // DIALOG: SELL OLD PHONE
    @Composable
    fun SellPhoneDialog(
        phoneTitle: String,
        instantCash: Int,
        onDismiss: () -> Unit
    ) {
        var upiId by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var isSubmitted by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (!isSubmitted) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Sell Old Phone", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Text("Instant cash pickup at your doorstep", fontSize = 11.sp, color = TextMuted)
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftBluePill,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(phoneTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        "₹$instantCash",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        color = NavyBlue
                                    )
                                    Text(
                                        " instant bank transfer",
                                        fontSize = 11.sp,
                                        color = TextMuted,
                                        modifier = Modifier.padding(bottom = 3.dp, start = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            "Instant UPI ID for Payment",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            placeholder = { Text("e.g. name@paytm", fontSize = 12.sp, color = TextSubtle) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            "Doorstep Pickup Address",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            placeholder = {
                                Text(
                                    "Flat / House No, Street, Area",
                                    fontSize = 12.sp,
                                    color = TextSubtle
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { isSubmitted = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                "Book Instant Cash Pickup",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceWhite
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(SuccessBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Pickup Scheduled!", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Order #SELL-9821.\nCashify agent will arrive in 2 hours for physical check. ₹$instantCash will be credited directly to your UPI instantly.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Text("Done", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                            }
                        }
                    }
                }
            }
        }
    }

    // DIALOG: REFURBISHED INFO
    @Composable
    fun RefurbishedInfoDialog(
        onDismiss: () -> Unit,
        onExploreCatalog: () -> Unit
    ) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Refurbished Phones", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Every refurbished phone undergoes our 32-point rigorous diagnostic test, battery health > 85%, and comes with a 6-month comprehensive warranty & 7-day money-back guarantee.",
                        fontSize = 12.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onExploreCatalog,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(
                            "Browse Certified Phones",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite
                        )
                    }
                }
            }
        }
    }

    // DIALOG: REPAIR SERVICE
    @Composable
    fun RepairServiceDialog(
        onDismiss: () -> Unit
    ) {
        var deviceModel by remember { mutableStateOf("iPhone 13") }
        var issue by remember { mutableStateOf("Screen Replacement") }
        var isBooked by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (!isBooked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Doorstep Phone Repair",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text("Certified technician comes to your location", fontSize = 11.sp, color = TextMuted)
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text("Device Model", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = deviceModel,
                            onValueChange = { deviceModel = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Issue Type", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = issue,
                            onValueChange = { issue = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftBluePill,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Includes 6-month screen warranty and 100% genuine parts.",
                                fontSize = 11.sp,
                                color = SoftBlueText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { isBooked = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Text(
                                "Book Doorstep Repair",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceWhite
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(SuccessBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Repair Booked!", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Technician assigned. You will receive a call within 30 minutes to confirm your appointment slot.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Done", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun StitchListingCard(
        title: String,
        colorSpec: String,
        conditionBadge: String,
        lenderName: String,
        lenderRating: String,
        rentalsCount: String,
        distance: String,
        monthlyRent: Double,
        originalRent: Double,
        discountTag: String,
        deposit: Double,
        auditTag: String,
        imageUrl: String,
        onClick: () -> Unit
    ) {
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            Column {
                // Photo Container with Badges & Offline Hardware Fallback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    DevicePhotoCard(
                        title = title,
                        colorSpec = colorSpec,
                        imageUrl = imageUrl
                    )

                    // Top badges overlay
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(SuccessGreen)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        conditionBadge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftBluePill
                            ) {
                                Text(
                                    "5-Mo Lock-In",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftBlueText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Favorite Button
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .border(1.dp, BorderLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Green Box Verification Banner
                Surface(
                    color = SuccessBadgeBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = DarkGreenText,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Original Box & IMEI Verified",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkGreenText
                            )
                        }
                        Text(
                            auditTag,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkGreenText
                        )
                    }
                }

                // Details Section
                Column(modifier = Modifier.padding(14.dp)) {
                    // Title and color
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            colorSpec,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Lender row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(SoftBluePill),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                lenderName.take(2).uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = SoftBlueText
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lenderName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = AlertDark,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(lenderRating, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text(" ($rentalsCount)", fontSize = 11.sp, color = TextMuted)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("• $distance", fontSize = 11.sp, color = TextMuted)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Price and Discount row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "₹${monthlyRent.toInt()}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextDark
                                )
                                Text(
                                    " / month",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                                if (originalRent > monthlyRent) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "₹${originalRent.toInt()}",
                                        fontSize = 12.sp,
                                        color = TextSubtle,
                                        textDecoration = TextDecoration.LineThrough,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "🔒 ₹${deposit.toInt()} refundable deposit",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DarkGreenPill
                            ) {
                                Text(
                                    discountTag,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SurfaceWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Age > 8 mos applied",
                                fontSize = 9.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action Button
                    PrimaryNavyButton(
                        text = "View Details",
                        onClick = onClick
                    )
                }
            }
        }
    }

