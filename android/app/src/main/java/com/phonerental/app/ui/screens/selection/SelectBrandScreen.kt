package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DemoDevice
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.components.PrimaryNavyButton
import com.phonerental.app.ui.theme.*

data class SmartphoneBrand(
    val id: String,
    val name: String,
    val subtitle: String,
    val logoType: BrandLogoType,
    val queryKeyword: String
)

enum class BrandLogoType {
    APPLE,
    SAMSUNG,
    ONEPLUS,
    XIAOMI,
    GOOGLE_PIXEL,
    VIVO,
    OPPO,
    REALME,
    MOTOROLA,
    IQOO,
    NOTHING,
    POCO,
    ASUS_ROG,
    INFINIX,
    TECNO,
    LAVA
}

@Composable
fun SelectBrandScreen(
    onBack: () -> Unit,
    onAppleClick: () -> Unit = {},
    onSamsungClick: () -> Unit = {},
    onVivoClick: () -> Unit = {},
    onOnePlusClick: () -> Unit = {},
    onXiaomiClick: () -> Unit = {},
    onOppoClick: () -> Unit = {},
    onRealmeClick: () -> Unit = {},
    onMotorolaClick: () -> Unit = {},
    onListingClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedBrandForDialog by remember { mutableStateOf<SmartphoneBrand?>(null) }

    // Exactly 16 brands matching the Stitch design
    val brandsList = remember {
        listOf(
            SmartphoneBrand("apple", "Apple", "iPhone & Pro Max Series", BrandLogoType.APPLE, "Apple"),
            SmartphoneBrand("samsung", "Samsung", "Galaxy S, Z & A Series", BrandLogoType.SAMSUNG, "Samsung"),
            SmartphoneBrand("oneplus", "OnePlus", "Flagship & Nord Series", BrandLogoType.ONEPLUS, "OnePlus"),
            SmartphoneBrand("xiaomi", "Xiaomi", "Xiaomi & Redmi Series", BrandLogoType.XIAOMI, "Xiaomi"),
            SmartphoneBrand("google", "Google Pixel", "Pixel 9, 8, Fold Series", BrandLogoType.GOOGLE_PIXEL, "Google"),
            SmartphoneBrand("vivo", "Vivo", "X100 Pro & V Portrait", BrandLogoType.VIVO, "Vivo"),
            SmartphoneBrand("oppo", "Oppo", "Find X & Reno Series", BrandLogoType.OPPO, "Oppo"),
            SmartphoneBrand("realme", "Realme", "GT & Number Series", BrandLogoType.REALME, "Realme"),
            SmartphoneBrand("motorola", "Motorola", "Razr 50 & Edge Series", BrandLogoType.MOTOROLA, "Motorola"),
            SmartphoneBrand("iqoo", "iQOO", "Gaming & Neo Lineup", BrandLogoType.IQOO, "iQOO"),
            SmartphoneBrand("nothing", "Nothing", "Phone (2), (2a) & (1)", BrandLogoType.NOTHING, "Nothing"),
            SmartphoneBrand("poco", "Poco", "F6 Pro & X Series", BrandLogoType.POCO, "Poco"),
            SmartphoneBrand("asus", "Asus ROG", "ROG Phone 8 Ultimate", BrandLogoType.ASUS_ROG, "ROG"),
            SmartphoneBrand("infinix", "Infinix", "Zero 30 & Note Series", BrandLogoType.INFINIX, "Infinix"),
            SmartphoneBrand("tecno", "Tecno", "Phantom & Camon Series", BrandLogoType.TECNO, "Tecno"),
            SmartphoneBrand("lava", "Lava", "Agni 5G & Blaze Curve", BrandLogoType.LAVA, "Lava")
        )
    }

    val filteredBrands = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            brandsList
        } else {
            val q = searchQuery.trim().lowercase()
            brandsList.filter {
                it.name.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
            }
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
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Back button + Logo square + Title
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(24.dp)
                            )
                        }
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
                            text = "Select Brand",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    // Right: Notifications + Profile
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
                onNavigate = onNavigate
            )
        },
        containerColor = LightBg
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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

            // 2. Section Heading: "Smartphone Brands"
            item {
                Text(
                    text = "Smartphone Brands",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                )
            }

            // 3. 2-Column Brand Grid
            items(filteredBrands.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BrandCard(
                        brand = pair[0],
                        modifier = Modifier.weight(1f),
                        onClick = {
                            when (pair[0].id) {
                                "apple" -> onAppleClick()
                                "samsung" -> onSamsungClick()
                                "vivo" -> onVivoClick()
                                "oneplus" -> onOnePlusClick()
                                "xiaomi" -> onXiaomiClick()
                                "oppo" -> onOppoClick()
                                "realme" -> onRealmeClick()
                                "motorola" -> onMotorolaClick()
                                else -> selectedBrandForDialog = pair[0]
                            }
                        }
                    )
                    if (pair.size > 1) {
                        BrandCard(
                            brand = pair[1],
                            modifier = Modifier.weight(1f),
                            onClick = {
                                when (pair[1].id) {
                                    "apple" -> onAppleClick()
                                    "samsung" -> onSamsungClick()
                                    "vivo" -> onVivoClick()
                                    "oneplus" -> onOnePlusClick()
                                    "xiaomi" -> onXiaomiClick()
                                    "oppo" -> onOppoClick()
                                    "realme" -> onRealmeClick()
                                    "motorola" -> onMotorolaClick()
                                    else -> selectedBrandForDialog = pair[1]
                                }
                            }
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // 4. Trust & Escrow Coverage Banner (Matching Stitch UI)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF0FDF4),
                    border = BorderStroke(1.dp, Color(0xFFDCFCE7)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFDCFCE7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Rent With Instant Escrow & Coverage",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "All rentals include transit insurance and damage protection across verified pincodes.",
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B),
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "Escrow Protected",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF059669)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "24h Fast Dispatch",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF059669)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Brand Model Selection Dialog / Sheet
    selectedBrandForDialog?.let { brand ->
        val matchingDevices = remember(brand) {
            DemoCatalog.devices.filter {
                it.brand.contains(brand.queryKeyword, ignoreCase = true) ||
                it.model.contains(brand.queryKeyword, ignoreCase = true)
            }
        }

        Dialog(onDismissRequest = { selectedBrandForDialog = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrandBadge(brand.logoType)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    brand.name,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    brand.subtitle,
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                        IconButton(
                            onClick = { selectedBrandForDialog = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "Close",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "Available ${brand.name} Phones",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (matchingDevices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "New 2026 stock arriving shortly",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                PrimaryNavyButton(
                                    text = "Notify Me On Restock",
                                    onClick = { selectedBrandForDialog = null }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            items(matchingDevices) { device ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedBrandForDialog = null
                                            onListingClick(device.id)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(device.imageUrl.ifBlank { DemoCatalog.getServerImageUrl(device.brand, device.model) })
                                                .crossfade(true)
                                                .placeholder(R.drawable.phone_placeholder)
                                                .error(R.drawable.phone_placeholder)
                                                .build(),
                                            contentDescription = device.model,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Fit
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                device.model,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A)
                                            )
                                            Text(
                                                "₹${device.rent.toInt()}/mo • Deposit ₹${device.deposit.toInt()}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF059669)
                                            )
                                        }
                                        Icon(
                                            Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    PrimaryNavyButton(
                        text = "Close",
                        onClick = { selectedBrandForDialog = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandCard(
    brand: SmartphoneBrand,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Brand Logo Box
            BrandBadge(brand.logoType)

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = brand.name,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = brand.subtitle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF64748B),
                lineHeight = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BrandBadge(type: BrandLogoType) {
    when (type) {
        BrandLogoType.APPLE -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_brand_apple),
                    contentDescription = "Apple",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        BrandLogoType.SAMSUNG -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1428A0)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "SAM",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
        BrandLogoType.ONEPLUS -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFEB0029)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "1+",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                )
            }
        }
        BrandLogoType.XIAOMI -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFF6900)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "mi",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
            }
        }
        BrandLogoType.GOOGLE_PIXEL -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "G",
                    color = Color(0xFF4285F4),
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            }
        }
        BrandLogoType.VIVO -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFEFF6FF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Vivo",
                    color = Color(0xFF2563EB),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        BrandLogoType.OPPO -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF0FDF4)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "oppo",
                    color = Color(0xFF16A34A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        BrandLogoType.REALME -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFC915)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "R",
                    color = Color.Black,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            }
        }
        BrandLogoType.MOTOROLA -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "M",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
        }
        BrandLogoType.IQOO -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFFBEB)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "iQOO",
                    color = Color(0xFFD97706),
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp
                )
            }
        }
        BrandLogoType.NOTHING -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F172A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Apps,
                    contentDescription = "Nothing",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        BrandLogoType.POCO -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFDE00)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "POCO",
                    color = Color.Black,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
            }
        }
        BrandLogoType.ASUS_ROG -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A1128)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "ROG",
                    color = Color(0xFFFF2A2A),
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp
                )
            }
        }
        BrandLogoType.INFINIX -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Infinix",
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }
        BrandLogoType.TECNO -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "TECNO",
                    color = Color(0xFF0284C7),
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp
                )
            }
        }
        BrandLogoType.LAVA -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "LAVA",
                    color = Color(0xFFDC2626),
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
            }
        }
    }
}

