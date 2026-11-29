package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import com.phonerental.app.ui.components.PhoneRentTopBar
import com.phonerental.app.ui.components.SectionHeader
import com.phonerental.app.ui.components.AppCard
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
    val listState = rememberLazyListState()

    // Load once per composition. Without this the feed would only ever be
    // fetched when the screen is first created.
    LaunchedEffect(Unit) {
        viewModel.loadListings()
        com.phonerental.app.data.local.DemoCatalog.loadCatalogInBackground()
    }

    // Refresh whenever the app returns to the foreground. This is the
    // single most important piece for "admin changed it but the app
    // doesn't show it": a one-shot LaunchedEffect(Unit) is NOT re-run on
    // resume, so a listing that went live while the user was elsewhere
    // never appeared.
    val lifecycleOwner = LocalLifecycleOwner.current
    val resumeTrigger = remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Bump the trigger so the LaunchedEffect below re-launches.
                resumeTrigger.value++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(resumeTrigger.value) {
        viewModel.loadListings(silent = true)
    }

    // Periodic background refresh so admin-moderated status changes
    // (approved / rented / returned) propagate without the user having to
    // reopen the app.
    LaunchedEffect(Unit) {
        viewModel.startPolling(intervalMs = 30_000L)
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.stopPolling() }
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
            PhoneRentTopBar(
                onNotificationClick = onNotifications,
                elevated = listState.canScrollBackward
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
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            // 1. SECTION HEADER ("Select Smartphone Brand")
            item {
                SectionHeader(
                    title = "Select Smartphone Brand",
                    subtitle = null,
                    modifier = Modifier.padding(horizontal = AppSpacing.xs, vertical = AppSpacing.xs)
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
                .background(Color.White)
                .padding(horizontal = 12.dp, vertical = 18.dp),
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
                    painter = painterResource(id = brand.logoRes),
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
