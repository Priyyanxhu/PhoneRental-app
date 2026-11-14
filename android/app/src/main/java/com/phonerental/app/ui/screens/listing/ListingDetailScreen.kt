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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

    val colorSpec = if (activeListing != null) {
        "${activeListing.condition_grade} • Pristine Condition"
    } else if (demoDevice.color.isNotBlank()) {
        "${demoDevice.color} • ${demoDevice.condition}"
    } else if (isIPhone16) {
        "Ultramarine • ₹79,900 Retail • 2026 Launch • Apple A18"
    } else {
        "Navy Blue • ₹98,900 Retail • 2026 Flagship • Galaxy AI"
    }

    // 100% MCQ / CLICK-ONLY STATE VARIABLES (NO KEYBOARD TYPING NEEDED)
    var ram by remember { mutableStateOf(if (isIPhone16) "8 GB" else "12 GB") }
    var storage by remember { mutableStateOf(if (isIPhone16) "128 GB" else "256 GB") }

    val availableColors = remember(deviceBrand, deviceModel) {
        getPhoneColors(deviceBrand, deviceModel)
    }

    var colorVariant by remember(availableColors) {
        mutableStateOf(availableColors.firstOrNull()?.first ?: if (isIPhone16) "Ultramarine" else "Navy Blue")
    }

    var batteryHealth by remember { mutableStateOf("98%") }

    // Carousel Image Selection State (0: Display ON Front, 1: Back Camera Module, 2: Profile Chassis)
    var carouselIndex by remember { mutableIntStateOf(0) }

    // Diagnostic MCQ Questions (Zero Keyboard Entry)
    var canReceiveCalls by remember { mutableStateOf("Yes, calls & network work 100%") }
    var screenOriginality by remember { mutableStateOf("Yes, original factory OEM screen") }
    var scratchesCondition by remember { mutableStateOf("Zero scratches / Flawless (Mint)") }
    var screenWorkingProperly by remember { mutableStateOf("Smooth touch & flawless display") }
    var cameraCondition by remember { mutableStateOf("Both Front & Back cameras 100% working") }
    var buttonsPresent by remember { mutableStateOf("All buttons present & clicky") }
    var hasOriginalBox by remember { mutableStateOf("Yes, have original box with matching IMEI") }
    var hasOriginalCharger by remember { mutableStateOf("Yes, have original fast charger & cable") }
    var purchasePeriod by remember { mutableStateOf("2026 (<6 mos)") }

    val verifiedImei = "358921098472910"
    var lockInAgreed by remember { mutableStateOf(false) }
    var lockInError by remember { mutableStateOf<String?>(null) }

    // Algorithmic Pricing Calculations
    val baseRent = if ((activeListing != null) && (activeListing.base_monthly_rent > 0)) {
        activeListing.base_monthly_rent
    } else if (isIPhone16) {
        3400.0
    } else if (storage == "512 GB" || storage == "1 TB") {
        3200.0
    } else {
        2750.0
    }

    val discountPct = 0.30
    val discountAmount = baseRent * discountPct
    val monthlyRent = baseRent - discountAmount
    val deposit = monthlyRent * 2
    val buyoutPrice = monthlyRent * 16

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Device Detail",
                onBack = onBack,
            )
        },
        bottomBar = {
            // STICKY BOTTOM BAR MATCHING EXACT DESIGN
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "₹${monthlyRent.toInt()}",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "/mo",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMuted,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Text(
                            text = "₹${deposit.toInt()} deposit (Refundable)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }

                    Button(
                        onClick = {
                            if (!lockInAgreed) {
                                lockInError = "Please accept the 5-Month Legal Lease Agreement below."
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
                            containerColor = NavyBlue,
                            contentColor = SurfaceWhite
                        ),
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        if (contractState.loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = SurfaceWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Request 5-Month Rental",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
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

            Spacer(modifier = Modifier.height(12.dp))

            // 1. HERO PHONE PREVIEW CAROUSEL CARD WITH SCREEN ON
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Badges Row inside Hero Card: Escrow Inspected & 1/3 Indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Escrow Inspected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkGreenText
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF475569)
                        ) {
                            Text(
                                text = "${carouselIndex + 1}/3",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // HERO VISUAL (Dynamic Display ON, Back Camera, or Side Profile)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (carouselIndex) {
                            0 -> {
                                // FRONT DISPLAY ON (Vibrant Wallpaper with Date, Time, Dynamic Island & Home Bar)
                                Surface(
                                    modifier = Modifier
                                        .width(180.dp)
                                        .height(270.dp),
                                    shape = RoundedCornerShape(32.dp),
                                    color = Color(0xFF1E1E24),
                                    border = BorderStroke(3.5.dp, Color(0xFF1E1E24)),
                                    shadowElevation = 8.dp
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(28.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color(0xFFFF6584),
                                                        Color(0xFFE056FD),
                                                        Color(0xFF686DE0)
                                                    )
                                                )
                                            )
                                            .padding(12.dp),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            // Dynamic Island Pill
                                            Surface(
                                                color = Color.Black,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .width(68.dp)
                                                    .height(18.dp)
                                            ) {}

                                            Spacer(modifier = Modifier.height(42.dp))

                                            // Display Date & Time
                                            Text(
                                                text = "Friday, September 20",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = SurfaceWhite.copy(alpha = 0.9f)
                                            )
                                            Text(
                                                text = "09:41",
                                                fontSize = 36.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SurfaceWhite
                                            )

                                            Spacer(modifier = Modifier.weight(1f))

                                            // Bottom Swipe Home Bar
                                            Surface(
                                                color = SurfaceWhite.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(3.dp),
                                                modifier = Modifier
                                                    .width(65.dp)
                                                    .height(3.5.dp)
                                                    .padding(bottom = 2.dp)
                                            ) {}
                                        }
                                    }
                                }
                            }
                            1 -> {
                                // BACK CAMERA MODULE (Dual/Triple Lenses with Premium Matte Chassis)
                                Surface(
                                    modifier = Modifier
                                        .width(180.dp)
                                        .height(270.dp),
                                    shape = RoundedCornerShape(32.dp),
                                    color = Color(0xFF1E293B),
                                    border = BorderStroke(3.dp, Color(0xFF334155)),
                                    shadowElevation = 8.dp
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.TopStart
                                    ) {
                                        // Camera bump island
                                        Surface(
                                            shape = RoundedCornerShape(22.dp),
                                            color = Color(0xFF0F172A),
                                            border = BorderStroke(1.5.dp, Color(0xFF475569)),
                                            modifier = Modifier
                                                .width(76.dp)
                                                .height(115.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceEvenly,
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                // Lens 1
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF1E293B))
                                                        .border(2.dp, Color(0xFF94A3B8), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF020617)))
                                                }
                                                // Lens 2
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF1E293B))
                                                        .border(2.dp, Color(0xFF94A3B8), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF020617)))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                // SIDE PROFILE / CHASSIS
                                Surface(
                                    modifier = Modifier
                                        .width(80.dp)
                                        .height(270.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF334155),
                                    border = BorderStroke(2.dp, Color(0xFF64748B)),
                                    shadowElevation = 8.dp
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Surface(color = Color(0xFF94A3B8), shape = RoundedCornerShape(4.dp), modifier = Modifier.width(4.dp).height(24.dp)) {}
                                        Surface(color = Color(0xFF94A3B8), shape = RoundedCornerShape(4.dp), modifier = Modifier.width(4.dp).height(32.dp)) {}
                                        Surface(color = Color(0xFF94A3B8), shape = RoundedCornerShape(4.dp), modifier = Modifier.width(4.dp).height(32.dp)) {}
                                        Spacer(modifier = Modifier.weight(1f))
                                        Surface(color = Color(0xFF0F172A), shape = RoundedCornerShape(2.dp), modifier = Modifier.width(16.dp).height(3.dp)) {}
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3 THUMBNAILS CAROUSEL SELECTOR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Thumbnail 1: Screen Front View (Checked)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (carouselIndex == 0) Color(0xFF38BDF8) else Color(0xFFF1F5F9),
                            border = BorderStroke(if (carouselIndex == 0) 2.dp else 1.dp, if (carouselIndex == 0) BrandBlue else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clickable { carouselIndex = 0 }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = if (carouselIndex == 0) SurfaceWhite else TextDark, modifier = Modifier.size(20.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(10.dp))
                                }
                            }
                        }

                        // Thumbnail 2: Back Camera Module
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (carouselIndex == 1) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                            border = BorderStroke(if (carouselIndex == 1) 2.dp else 1.dp, if (carouselIndex == 1) NavyBlue else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clickable { carouselIndex = 1 }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = if (carouselIndex == 1) SurfaceWhite else TextDark, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Thumbnail 3: Profile / Sound View (Checked)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (carouselIndex == 2) Color(0xFF475569) else Color(0xFFF1F5F9),
                            border = BorderStroke(if (carouselIndex == 2) 2.dp else 1.dp, if (carouselIndex == 2) NavyBlue else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clickable { carouselIndex = 2 }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = if (carouselIndex == 2) SurfaceWhite else TextDark, modifier = Modifier.size(20.dp))
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(10.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. BADGES ROW: Grade A • Like New & Battery Health
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SuccessBadgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Grade A • Like New",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkGreenText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SoftBluePill
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "$batteryHealth Battery Health",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. TITLE & RETAIL SUBTITLE
            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = colorSpec,
                fontSize = 12.sp,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 4. VERIFIED HOST CARD (Vikramaditya S. / Verified Lender)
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
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("VS", fontSize = 14.sp, fontWeight = FontWeight.Black, color = SurfaceWhite)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(10.dp))
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Vikramaditya S.", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("4.9", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Text("42 successful rentals • 100% on-time returns", fontSize = 11.sp, color = TextMuted)
                                Text("📍 Bandra West, Mumbai (1.8 km away)", fontSize = 10.5.sp, color = TextMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Escrow Backed & Box Verified", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SoftBluePill
                        ) {
                            Text(
                                "Verified Host",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Algorithmic Rate Calculation", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                            Text("Dynamic Deprec.", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BrandBlue, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Base Monthly Rent", fontSize = 12.sp, color = TextMuted)
                        Text("₹${baseRent.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Hardware Age", fontSize = 12.sp, color = TextMuted)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                        }
                        Text("10 Mos (Since Retail Activation)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Age Discount (Age > 8 mos)", fontSize = 12.sp, color = TextMuted)
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(shape = RoundedCornerShape(4.dp), color = SuccessBadgeBg) {
                                Text("-30%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                        Text("-₹${discountAmount.toInt()}/mo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Final Contract Rent", fontSize = 11.sp, color = TextMuted)
                            Text("₹${monthlyRent.toInt()}/month", fontSize = 18.sp, fontWeight = FontWeight.Black, color = TextDark)
                        }

                        Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                            Text(
                                "Rate Locked for 5 Months",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. CONTRACT TERMS SECTION
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Contract Terms", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Icon(Icons.Outlined.Description, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mandatory 5-Month Lock-in Card
            Surface(
                color = Color(0xFFF0F7FF),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mandatory 5-Month Lock-in Period", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = SoftBluePill) {
                            Text("Lender Capital Protection", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = BrandBlue, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Guarantees steady tenure. Early returns convert remaining balance to safe credits.",
                        fontSize = 11.sp,
                        color = TextMuted,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2 Side-by-Side Cards: Refundable Deposit & Post-Rental Buyout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Refundable Deposit Card
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refundable Deposit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("₹${deposit.toInt()}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Held in neutral bank escrow refunded within 24h of return.", fontSize = 9.5.sp, color = TextMuted, lineHeight = 13.sp)
                    }
                }

                // Post-Rental Buyout Card
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Post-Rental Buyout", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("₹${buyoutPrice.toInt()}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("100% of ₹${(monthlyRent * 5).toInt()} rental spent credited directly to buyout.", fontSize = 9.5.sp, color = TextMuted, lineHeight = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Institutional Escrow Assurance Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Institutional Escrow Assurance", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Protected by Escrow: Payments held securely and settled to the lender on a T+1 schedule after doorstep physical test & IMEI inspection.",
                            fontSize = 10.5.sp,
                            color = TextMuted,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Inspected Delivery Available Today Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.HeadsetMic, contentDescription = null, tint = TextDark, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Inspected Delivery Available Today", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Agent handles on-spot IMEI pairing checklist", fontSize = 10.5.sp, color = TextMuted)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 7. ZERO-TYPING MCQ VARIANT & DIAGNOSTIC AUDIT (USER REQUESTED MCQ FORMAT)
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

                    // Q1: RAM Capacity Variant (MCQ Chips)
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

                    // Q2: Internal Storage Variant (MCQ Chips)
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

                    Spacer(modifier = Modifier.height(12.dp))

                    // Q3: Official Color Variant for this Model (MCQ Chips with Color Dots)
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

                    // Q4: Battery Health % (MCQ Chips)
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

            // 8. PHYSICAL & FUNCTIONAL MCQ DIAGNOSTIC AUDIT (USER QUESTIONS)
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

                    Spacer(modifier = Modifier.height(8.dp))

                    // 1-Click: Select All Flawless / Pristine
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

                    // MCQ 5: Can your phone receive calls?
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

                    // MCQ 6: Is your phone's screen original?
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

                    // MCQ 7: Does your phone have any scratches?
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

                    // MCQ 8: Does your phone's screen work properly?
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

                    // MCQ 9: Front and back camera working or not?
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

                    // MCQ 10: Does your phone have all buttons present?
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

                    // MCQ 11: Original packaging box?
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

                    // MCQ 12: Original fast charger?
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

            // 9. VERIFIED IMEI & INVOICE OCR CHIP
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
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 10. 5-MONTH BINDING LEGAL PHONE LENDING AGREEMENT FORM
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

            Spacer(modifier = Modifier.height(20.dp))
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
