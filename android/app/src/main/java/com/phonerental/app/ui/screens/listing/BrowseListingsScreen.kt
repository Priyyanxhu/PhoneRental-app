package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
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
    var showTabletDialog by remember { mutableStateOf(false) }
    var showLaptopDialog by remember { mutableStateOf(false) }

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
    val monthlyRentPayout = remember(calcBrand, calcModel, calcCondition) {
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
        (baseRent * conditionMultiplier).toInt()
    }

    // Filtered device catalog dynamically responding to user's search and category
    val displayDevices = remember(searchQuery, selectedCategory, state.listings) {
        val baseList = if (state.listings.isNotEmpty()) {
            state.listings.map { listing ->
                val monthlyRent = if (listing.base_monthly_rent > 0) listing.base_monthly_rent * 0.70 else 0.0
                val primaryPhoto = listing.box_photo_url ?: DemoCatalog.getPhonePhoto(listing.brand, listing.model)
                DemoDevice(
                    id = listing.id,
                    title = "${listing.brand} ${listing.model}",
                    brand = listing.brand,
                    model = listing.model,
                    color = "Factory Unlocked",
                    condition = "Grade A • ${listing.condition_grade.replaceFirstChar { it.uppercase() }}",
                    lender = "Listed by host",
                    rating = "",
                    rentalsCount = "",
                    distance = "",
                    rent = monthlyRent,
                    originalRent = listing.base_monthly_rent,
                    discount = if (listing.base_monthly_rent > 0) "30% Auto-Discount" else "",
                    deposit = (monthlyRent * 2),
                    audit = "AUDIT #${listing.id.takeLast(4).uppercase()}",
                    imageUrl = primaryPhoto,
                    galleryPhotos = listOf(primaryPhoto)
                )
            }
        } else {
            emptyList()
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
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Logo & Brand Name (Stitch Design)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = "PhoneRent Logo",
                                tint = SurfaceWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "PhoneRent",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    // Right: Notification Bell & Profile Avatar Icons
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNotifications,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onProfile,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = "Profile",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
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
            item {
                OfflineTopBarPill(
                    visible = state.error != null,
                    onRetryClick = { viewModel.loadListings() }
                )
            }

            // 1. Structured Search & Filter Bar (Matching Stitch UI)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search iPhone, Samsung Galaxy, Pixel...",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF0F172A)
                    ),
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .height(20.dp)
                                    .width(1.dp)
                                    .background(Color(0xFFE2E8F0))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "Filter",
                                    tint = Color(0xFF64748B),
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
                        focusedBorderColor = Color(0xFFCBD5E1),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    )
                )
            }

            // 2. LENDER PROMOTIONAL HERO BANNER (Matching Reference Screen)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF07241E),
                                        Color(0xFF063B31),
                                        Color(0xFF092921)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Top Row: Bolt Icon on Left, 100% SAFE Badge on Right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF133E35)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF133E35).copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Payments,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "100% SAFE",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Heading
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "Earn up to ",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "₹4,000",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF34D399)
                                )
                                Text(
                                    text = "/mo",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "renting your idle devices",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Guaranteed payouts backed by secure escrow custody & full damage protection.",
                                fontSize = 12.sp,
                                color = Color(0xFFCBD5E1),
                                lineHeight = 16.sp,
                                maxLines = 2
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = onCreateListing,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "List Device Now →",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 3. RENTAL CATEGORIES HEADER (Matching Reference Screen)
            item {
                Text(
                    text = "Rental Categories",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                )
            }

            // 4. 2x2 RENTAL CATEGORIES GRID (Phone, Tablet, Laptop, Delivery Tracking)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RentalCategoryCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(165.dp),
                            title = "Phone",
                            imageRes = R.drawable.category_phone,
                            iconFallback = Icons.Outlined.Smartphone,
                            onClick = { onPhoneSelection() }
                        )
                        RentalCategoryCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(165.dp),
                            title = "Tablet",
                            imageRes = R.drawable.category_tablet,
                            iconFallback = Icons.Outlined.TabletMac,
                            onClick = { showTabletDialog = true }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RentalCategoryCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(165.dp),
                            title = "Laptop",
                            imageRes = R.drawable.category_laptop,
                            iconFallback = Icons.Outlined.LaptopMac,
                            onClick = { showLaptopDialog = true }
                        )
                        RentalCategoryCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(165.dp),
                            title = "Delivery Tracking",
                            imageRes = R.drawable.category_delivery,
                            iconFallback = Icons.Outlined.LocalShipping,
                            onClick = { onTrackDelivery() }
                        )
                    }
                }
            }

            // 4. Dynamic Search Results (Matching Stitch UI search)
            if (searchQuery.isNotBlank()) {
                item {
                    Text(
                        text = "Search Results (${displayDevices.size} phones found)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (displayDevices.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "No Smartphones Found",
                            subtitle = "No phones match \"$searchQuery\". Try checking the spelling or switch brand categories.",
                            icon = Icons.Outlined.SearchOff,
                            actionButtonText = "Reset Search Filters",
                            onActionClick = {
                                searchQuery = ""
                                selectedCategory = "All Devices"
                            }
                        )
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
            } else {
                if (displayDevices.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Outlined.Smartphone,
                                    contentDescription = null,
                                    tint = NavyBlue,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "No Active Listings Yet",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Real listings created by phone lenders will appear here live. Be the first to list your smartphone on lease!",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                PrimaryNavyButton(
                                    text = "List Your Smartphone",
                                    onClick = onCreateListing,
                                    modifier = Modifier.fillMaxWidth(0.7f)
                                )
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

        // DIALOG 2: TABLET RENTALS
        if (showTabletDialog) {
            Dialog(onDismissRequest = { showTabletDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SoftBluePill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.TabletMac,
                                contentDescription = null,
                                tint = SoftBlueText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "Tablet Rentals",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "iPads, Android tablets & stylus accessories",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Rent Apple iPad Pro M4, iPad Air 13\", and Samsung Galaxy Tab S10 Ultra with genuine Apple Pencil or S-Pen. Protected by PhoneRent Escrow & Doorstep Delhivery delivery.",
                            fontSize = 13.sp,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        PrimaryNavyButton(
                            text = "Explore Tablets",
                            onClick = { showTabletDialog = false }
                        )
                    }
                }
            }
        }

        // DIALOG 3: LAPTOP RENTALS
        if (showLaptopDialog) {
            Dialog(onDismissRequest = { showLaptopDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SoftBluePill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.LaptopMac,
                                contentDescription = null,
                                tint = SoftBlueText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "Laptop Rentals",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "MacBooks, high-end gaming & work laptops",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "MacBook Pro M3 Max, Dell XPS 16, and Asus ROG Gaming laptops available for rent with zero-deposit verified corporate terms and full transit insurance.",
                            fontSize = 13.sp,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        PrimaryNavyButton(
                            text = "Explore Laptops",
                            onClick = { showLaptopDialog = false }
                        )
                    }
                }
            }
        }
    }
}


    // 2x2 RENTAL CATEGORY CARD COMPONENT (Matching Reference Screen Exactly)
    @Composable
    fun RentalCategoryCard(
        title: String,
        modifier: Modifier = Modifier,
        subtitle: String? = null,
        imageUrl: String? = null,
        imageRes: Int? = null,
        iconFallback: ImageVector,
        onClick: () -> Unit
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Top Image Container matching reference image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageRes != null) {
                        Image(
                            painter = painterResource(id = imageRes),
                            contentDescription = title,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else if (!imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(imageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = title,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            iconFallback,
                            contentDescription = title,
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
                        if (lenderRating.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = AlertDark,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(lenderRating, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            if (rentalsCount.isNotBlank()) {
                                Text(" ($rentalsCount)", fontSize = 11.sp, color = TextMuted)
                            }
                        }
                        if (distance.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("• $distance", fontSize = 11.sp, color = TextMuted)
                        }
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


