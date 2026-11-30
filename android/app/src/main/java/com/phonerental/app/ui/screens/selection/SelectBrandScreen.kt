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
    onGoogleClick: () -> Unit = {},
    onVivoClick: () -> Unit = {},
    onOnePlusClick: () -> Unit = {},
    onXiaomiClick: () -> Unit = {},
    onOppoClick: () -> Unit = {},
    onRealmeClick: () -> Unit = {},
    onMotorolaClick: () -> Unit = {},
    onIqooClick: () -> Unit = {},
    onPocoClick: () -> Unit = {},
    onInfinixClick: () -> Unit = {},
    onAsusRogClick: () -> Unit = {},
    onLavaClick: () -> Unit = {},
    onTecnoClick: () -> Unit = {},
    onNothingClick: () -> Unit = {},
    onListingClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    LaunchedEffect(Unit) {
        DemoCatalog.loadCatalogInBackground()
    }

    var selectedBrandForDialog by remember { mutableStateOf<SmartphoneBrand?>(null) }

    // Exactly 16 brands matching the Stitch design
    val brandsList = remember {
        listOf(
            SmartphoneBrand("samsung", "Samsung", "Galaxy S26, Z Fold/Flip 8 & A Series", BrandLogoType.SAMSUNG, "Samsung"),
            SmartphoneBrand("google", "Google Pixel", "Pixel 10a, 11 & Pro Fold Series", BrandLogoType.GOOGLE_PIXEL, "Google"),
            SmartphoneBrand("oneplus", "OnePlus", "OnePlus Nord 6 & CE 6 Series", BrandLogoType.ONEPLUS, "OnePlus"),
            SmartphoneBrand("xiaomi", "Xiaomi", "Xiaomi 17 & Redmi Series", BrandLogoType.XIAOMI, "Xiaomi"),
            SmartphoneBrand("vivo", "Vivo", "X300, V80, V70 & T5 Series", BrandLogoType.VIVO, "Vivo"),
            SmartphoneBrand("oppo", "Oppo", "Find X10/X9, Reno 15/16, F35 & K14 Series", BrandLogoType.OPPO, "Oppo"),
            SmartphoneBrand("realme", "Realme", "Realme 16 & P4 Series", BrandLogoType.REALME, "Realme"),
            SmartphoneBrand("motorola", "Motorola", "Edge 70, Signature & Razr Fold", BrandLogoType.MOTOROLA, "Motorola"),
            SmartphoneBrand("iqoo", "iQOO", "IQOO 15R & Z11 Series", BrandLogoType.IQOO, "iQOO"),
            SmartphoneBrand("nothing", "Nothing", "Phone 4a Pro, 4a & 4b", BrandLogoType.NOTHING, "Nothing"),
            SmartphoneBrand("poco", "POCO", "POCO X8 Pro Max, Pro & Power", BrandLogoType.POCO, "Poco"),
            SmartphoneBrand("infinix", "Infinix", "Zero 30 & Note Series", BrandLogoType.INFINIX, "Infinix"),
            SmartphoneBrand("tecno", "Tecno", "Phantom & Camon Series", BrandLogoType.TECNO, "Tecno"),
            SmartphoneBrand("apple", "Apple", "iPhone & Pro Max Series", BrandLogoType.APPLE, "Apple"),
            SmartphoneBrand("asus", "Asus ROG", "ROG Phone 8 Ultimate", BrandLogoType.ASUS_ROG, "ROG"),
            SmartphoneBrand("lava", "Lava", "Agni 5G & Blaze Curve", BrandLogoType.LAVA, "Lava")
        )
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

                    // Right: Notifications only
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
        containerColor = Color.White
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Section Heading: "Select Smartphone Brand"
            item {
                Text(
                    text = "Select Smartphone Brand",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                )
            }

            // 2. 2-Column Brand Grid
            items(brandsList.chunked(2)) { pair ->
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
                                "google" -> onGoogleClick()
                                "vivo" -> onVivoClick()
                                "oneplus" -> onOnePlusClick()
                                "xiaomi" -> onXiaomiClick()
                                "oppo" -> onOppoClick()
                                "realme" -> onRealmeClick()
                                "motorola" -> onMotorolaClick()
                                "iqoo" -> onIqooClick()
                                "poco" -> onPocoClick()
                                "infinix" -> onInfinixClick()
                                "asus" -> onAsusRogClick()
                                "lava" -> onLavaClick()
                                "tecno" -> onTecnoClick()
                                "nothing" -> onNothingClick()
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
                                    "google" -> onGoogleClick()
                                    "vivo" -> onVivoClick()
                                    "oneplus" -> onOnePlusClick()
                                    "xiaomi" -> onXiaomiClick()
                                    "oppo" -> onOppoClick()
                                    "realme" -> onRealmeClick()
                                    "motorola" -> onMotorolaClick()
                                    "iqoo" -> onIqooClick()
                                    "poco" -> onPocoClick()
                                    "infinix" -> onInfinixClick()
                                    "asus" -> onAsusRogClick()
                                    "lava" -> onLavaClick()
                                    "tecno" -> onTecnoClick()
                                    "nothing" -> onNothingClick()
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
        val _version = DemoCatalog.catalogVersion
        val matchingDevices = remember(brand, _version, DemoCatalog.devices) {
            val list = DemoCatalog.devices.filter {
                it.brand.contains(brand.queryKeyword, ignoreCase = true) ||
                it.model.contains(brand.queryKeyword, ignoreCase = true)
            }
            if (list.isNotEmpty()) {
                list
            } else {
                DemoCatalog.getBrandModels(brand.queryKeyword).map { item ->
                    DemoCatalog.getDeviceById(item.id)
                }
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
                            BrandBadge(
                                type = brand.logoType,
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(44.dp)
                            )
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
                                        val context = LocalContext.current
                                        val catalogVersion = DemoCatalog.catalogVersion
                                        val localRes = remember(device.brand, device.model) {
                                            DemoCatalog.getLocalDrawableForModel(context, device.brand, device.model)
                                        }
                                        val imageSource = remember(device.brand, device.model, device.imageUrl, catalogVersion) {
                                            DemoCatalog.resolveCardImageSource(
                                                context,
                                                device.brand,
                                                device.model,
                                                device.imageUrl.takeIf { it.isNotBlank() && !it.contains("unsplash") }
                                            )
                                        }
                                        val imageRequest = remember(imageSource, localRes) {
                                            val fallback = if (localRes != 0) localRes else R.drawable.phone_placeholder
                                            ImageRequest.Builder(context)
                                                .data(imageSource)
                                                .size(180)
                                                .crossfade(100)
                                                .allowHardware(true)
                                                .allowRgb565(true)
                                                .placeholder(fallback)
                                                .error(fallback)
                                                .build()
                                        }

                                        AsyncImage(
                                            model = imageRequest,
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
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = getBrandLogoRes(brand.logoType)),
                    contentDescription = brand.name,
                    modifier = Modifier
                        .fillMaxHeight()
                        .wrapContentWidth(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = brand.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun getBrandLogoRes(type: BrandLogoType): Int = when (type) {
    BrandLogoType.APPLE        -> R.drawable.ic_brand_apple
    BrandLogoType.SAMSUNG      -> R.drawable.ic_brand_samsung
    BrandLogoType.ONEPLUS      -> R.drawable.ic_brand_oneplus
    BrandLogoType.XIAOMI       -> R.drawable.ic_brand_xiaomi
    BrandLogoType.GOOGLE_PIXEL -> R.drawable.ic_brand_google
    BrandLogoType.VIVO         -> R.drawable.ic_brand_vivo
    BrandLogoType.OPPO         -> R.drawable.ic_brand_oppo
    BrandLogoType.REALME       -> R.drawable.ic_brand_realme
    BrandLogoType.MOTOROLA     -> R.drawable.ic_brand_motorola
    BrandLogoType.IQOO         -> R.drawable.ic_brand_iqoo
    BrandLogoType.NOTHING      -> R.drawable.ic_brand_nothing
    BrandLogoType.POCO         -> R.drawable.ic_brand_poco
    BrandLogoType.ASUS_ROG     -> R.drawable.ic_brand_asus_rog
    BrandLogoType.INFINIX      -> R.drawable.ic_brand_infinix
    BrandLogoType.TECNO        -> R.drawable.ic_brand_tecno
    BrandLogoType.LAVA         -> R.drawable.ic_brand_lava
}

@Composable
private fun BrandBadge(
    type: BrandLogoType,
    modifier: Modifier = Modifier
) {
    val (bgColor, borderColor, logoRes) = when (type) {
        BrandLogoType.APPLE        -> Triple(Color(0xFFF8FAFC), Color(0xFFE2E8F0), R.drawable.ic_brand_apple)
        BrandLogoType.SAMSUNG      -> Triple(Color(0xFFF8FAFC), Color(0xFFE2E8F0), R.drawable.ic_brand_samsung)
        BrandLogoType.ONEPLUS      -> Triple(Color(0xFFFEF2F2), Color(0xFFFEE2E2), R.drawable.ic_brand_oneplus)
        BrandLogoType.XIAOMI       -> Triple(Color(0xFFFFF7ED), Color(0xFFFFEDD5), R.drawable.ic_brand_xiaomi)
        BrandLogoType.GOOGLE_PIXEL -> Triple(Color(0xFFFFFFFF), Color(0xFFE2E8F0), R.drawable.ic_brand_google)
        BrandLogoType.VIVO         -> Triple(Color(0xFFEEF2FF), Color(0xFFE0E7FF), R.drawable.ic_brand_vivo)
        BrandLogoType.OPPO         -> Triple(Color(0xFFF0FDF4), Color(0xFFDCFCE7), R.drawable.ic_brand_oppo)
        BrandLogoType.REALME       -> Triple(Color(0xFFFFFBEB), Color(0xFFFEF3C7), R.drawable.ic_brand_realme)
        BrandLogoType.MOTOROLA     -> Triple(Color(0xFFF0F9FF), Color(0xFFE0F2FE), R.drawable.ic_brand_motorola)
        BrandLogoType.IQOO         -> Triple(Color(0xFFFEF9C3), Color(0xFFFEF08A), R.drawable.ic_brand_iqoo)
        BrandLogoType.NOTHING      -> Triple(Color(0xFFF8FAFC), Color(0xFFE2E8F0), R.drawable.ic_brand_nothing)
        BrandLogoType.POCO         -> Triple(Color(0xFFFEF9C3), Color(0xFFFEF08A), R.drawable.ic_brand_poco)
        BrandLogoType.ASUS_ROG     -> Triple(Color(0xFF0F172A), Color(0xFF1E293B), R.drawable.ic_brand_asus_rog)
        BrandLogoType.INFINIX      -> Triple(Color(0xFFF8FAFC), Color(0xFFE2E8F0), R.drawable.ic_brand_infinix)
        BrandLogoType.TECNO        -> Triple(Color(0xFFEFF6FF), Color(0xFFDBEAFE), R.drawable.ic_brand_tecno)
        BrandLogoType.LAVA         -> Triple(Color(0xFFFEF2F2), Color(0xFFFEE2E2), R.drawable.ic_brand_lava)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = logoRes),
            contentDescription = type.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

