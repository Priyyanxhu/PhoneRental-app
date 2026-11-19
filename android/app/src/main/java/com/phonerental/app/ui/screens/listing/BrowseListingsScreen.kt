package com.phonerental.app.ui.screens.listing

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.R
import com.phonerental.app.data.remote.dto.BannerDto
import com.phonerental.app.ui.components.OfflineTopBarPill
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ListingViewModel

data class HomeSmartphoneBrand(
    val id: String,
    val name: String,
    val logoRes: Int
)

@Composable
fun BrowseListingsScreen(
    onListingClick: (String) -> Unit = {},
    onCreateListing: () -> Unit = {},
    onMyContracts: () -> Unit = {},
    onDashboard: () -> Unit = {},
    onPayments: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onTrackDelivery: () -> Unit = {},
    onPhoneSelection: () -> Unit = {},
    onTabletClick: () -> Unit = {},
    onLaptopClick: () -> Unit = {},
    onDedicatedPageClick: (String) -> Unit = {},
    onBannerRouteClick: (String) -> Unit = {},
    onDeviceDetailsClick: (brand: String, model: String) -> Unit = { _, _ -> onPhoneSelection() },
    onProfile: () -> Unit = onDashboard,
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
    onTecnoClick: () -> Unit = {},
    onNothingClick: () -> Unit = {},
    onLavaClick: () -> Unit = {},
    viewModel: ListingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadListings()
    }

    // Exact 13 brand cards in the order matching the Stitch UI design (Screen 49527477efca4bc3a86e3a7b008d55ec)
    val brandsList = remember {
        listOf(
            HomeSmartphoneBrand("samsung", "Samsung", R.drawable.ic_brand_samsung),
            HomeSmartphoneBrand("google", "Google Pixel", R.drawable.ic_brand_google),
            HomeSmartphoneBrand("oneplus", "OnePlus", R.drawable.ic_brand_oneplus),
            HomeSmartphoneBrand("xiaomi", "Xiaomi", R.drawable.ic_brand_xiaomi),
            HomeSmartphoneBrand("vivo", "Vivo", R.drawable.ic_brand_vivo),
            HomeSmartphoneBrand("oppo", "Oppo", R.drawable.ic_brand_oppo),
            HomeSmartphoneBrand("realme", "Realme", R.drawable.ic_brand_realme),
            HomeSmartphoneBrand("motorola", "Motorola", R.drawable.ic_brand_motorola),
            HomeSmartphoneBrand("iqoo", "iQOO", R.drawable.ic_brand_iqoo),
            HomeSmartphoneBrand("nothing", "Nothing", R.drawable.ic_brand_nothing),
            HomeSmartphoneBrand("poco", "POCO", R.drawable.ic_brand_poco),
            HomeSmartphoneBrand("infinix", "Infinix", R.drawable.ic_brand_infinix),
            HomeSmartphoneBrand("tecno", "Tecno", R.drawable.ic_brand_tecno)
        )
    }

    val onBrandClick: (String) -> Unit = { brandId ->
        when (brandId) {
            "samsung" -> onSamsungClick()
            "google" -> onGoogleClick()
            "oneplus" -> onOnePlusClick()
            "xiaomi" -> onXiaomiClick()
            "vivo" -> onVivoClick()
            "oppo" -> onOppoClick()
            "realme" -> onRealmeClick()
            "motorola" -> onMotorolaClick()
            "iqoo" -> onIqooClick()
            "nothing" -> onNothingClick()
            "poco" -> onPocoClick()
            "infinix" -> onInfinixClick()
            "tecno" -> onTecnoClick()
            "apple" -> onAppleClick()
            "lava" -> onLavaClick()
            else -> onPhoneSelection()
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Logo & Brand Name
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
                                tint = Color.White,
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

                    // Right: Notification Bell Icon with green unread dot
                    IconButton(
                        onClick = onNotifications,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(24.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                                    .border(1.dp, Color.White, CircleShape)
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
                        "payments", "devices" -> onPayments()
                        "profile" -> onProfile()
                        "dashboard" -> onDashboard()
                    }
                }
            )
        },
        containerColor = Color.White
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OfflineTopBarPill(
                    visible = state.error != null,
                    onRetryClick = { viewModel.loadListings() }
                )
            }

            // DYNAMIC ADMIN BANNERS CAROUSEL / CARDS
            if (state.banners.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.banners.forEach { banner ->
                            DynamicAdminBannerCard(
                                banner = banner,
                                onBannerClick = onBannerRouteClick
                            )
                        }
                    }
                }
            }

            // 1. SECTION HEADER ("Select Smartphone Brand")
            item {
                Text(
                    text = "Select Smartphone Brand",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                )
            }

            // 3. 2-COLUMN BRAND CARDS GRID
            items(brandsList.chunked(2)) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeBrandCard(
                        brand = row[0],
                        modifier = Modifier.weight(1f),
                        onClick = { onBrandClick(row[0].id) }
                    )
                    if (row.size > 1) {
                        HomeBrandCard(
                            brand = row[1],
                            modifier = Modifier.weight(1f),
                            onClick = { onBrandClick(row[1].id) }
                        )
                    } else {
                        // Empty slot matching row 7 column 2 in Stitch UI
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Bottom space for comfortable scroll clearance above bottom nav
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DynamicAdminBannerCard(
    banner: BannerDto,
    onBannerClick: (String) -> Unit
) {
    val bgColor = try {
        Color(android.graphics.Color.parseColor(banner.bg_color ?: "#0F172A"))
    } catch (_: Exception) {
        Color(0xFF0F172A)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onBannerClick(banner.link_target ?: "phone_selection") }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                banner.badge?.takeIf { it.isNotBlank() }?.let { badge ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = banner.title ?: "Special Offer",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                banner.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = sub,
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        lineHeight = 15.sp
                    )
                }
            }
            if (banner.has_arrow) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeBrandCard(
    brand: HomeSmartphoneBrand,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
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
            // Brand Logo directly placed on white card background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = brand.logoRes),
                    contentDescription = brand.name,
                    modifier = Modifier
                        .fillMaxHeight()
                        .wrapContentWidth(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Brand Label
            Text(
                text = brand.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
