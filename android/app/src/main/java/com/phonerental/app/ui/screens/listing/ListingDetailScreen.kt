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
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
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
    contractViewModel: ContractViewModel = hiltViewModel()
) {
    val state by listingViewModel.state.collectAsState()
    val contractState by contractViewModel.state.collectAsState()
    val listing = state.selectedListing

    var selectedImageIndex by remember { mutableIntStateOf(0) }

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

    // Default demo values if loading a demo id
    val activeListing = if (!listingId.startsWith("demo-")) listing else null
    val isDemo = activeListing == null
    val title = activeListing?.let { "${it.brand} ${it.model} • 256 GB" } ?: demoDevice.title
    val colorSpec = activeListing?.let { "Natural Titanium • Battery Health 98% • No Scratches" } ?: "${demoDevice.color} • ${demoDevice.condition}"
    val baseRent = activeListing?.base_monthly_rent ?: demoDevice.originalRent
    val monthlyRent = activeListing?.let { if (it.base_monthly_rent > 0) it.base_monthly_rent * 0.70 else 2450.0 } ?: demoDevice.rent
    val discountAmount = baseRent - monthlyRent
    val deposit = activeListing?.let { monthlyRent * 2 } ?: demoDevice.deposit
    val buyout = activeListing?.buyout_price ?: (monthlyRent * 16)

    val thumbnails = if (activeListing != null) {
        listOf(
            activeListing.box_photo_url ?: DemoCatalog.getPhonePhoto(activeListing.brand, activeListing.model),
            "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop",
            "https://images.unsplash.com/photo-1580910051074-3eb694886505?w=800&auto=format&fit=crop",
            "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop"
        )
    } else {
        demoDevice.galleryPhotos.ifEmpty {
            listOf(
                demoDevice.imageUrl,
                "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1580910051074-3eb694886505?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop"
            )
        }
    }

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Device Detail",
                onBack = onBack
            )
        },
        bottomBar = {
            // Sticky Bottom Bar
            Surface(
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    contractState.error?.let { err ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            ErrorBanner(err)
                        }
                    }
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
                                    "₹${monthlyRent.toInt()}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextDark
                                )
                                Text(
                                    " /mo",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            Text(
                                "₹${deposit.toInt()} deposit (Refundable)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SuccessGreen
                            )
                        }

                        Button(
                            onClick = {
                                if (activeListing != null) {
                                    contractViewModel.rent(activeListing.id, DateUtils.todayApi())
                                } else {
                                    onRentRequested("contract-demo-1")
                                }
                            },
                            enabled = !contractState.loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyBlue,
                                contentColor = SurfaceWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                "Request 5-Month Rental",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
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
        ) {
            // Sub-nav row (Back to Browse, Share, Favorite)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = {
                        ShareUtils.shareApp(detailContext, "Rent $title on PhoneRent for ₹${monthlyRent.toInt()}/month!")
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share", tint = TextDark, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { isFavorite = !isFavorite }) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Danger else TextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Hero Gallery Component
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val localRes = DemoCatalog.getLocalDrawableRes(title, colorSpec)
                        val currentImg = thumbnails.getOrElse(selectedImageIndex) { thumbnails.firstOrNull() ?: "" }
                        val context = LocalContext.current

                        if (selectedImageIndex == 0 || !currentImg.startsWith("http")) {
                            Image(
                                painter = painterResource(id = localRes),
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(currentImg)
                                    .crossfade(true)
                                    .placeholder(localRes)
                                    .error(localRes)
                                    .build(),
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            )
                        }

                        // Escrow Inspected pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .padding(12.dp)
                                .align(Alignment.TopStart)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Escrow Inspected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }
                        }

                        // Counter pill (1/4)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavyDark.copy(alpha = 0.75f),
                            modifier = Modifier
                                .padding(12.dp)
                                .align(Alignment.TopEnd)
                        ) {
                            Text(
                                "${selectedImageIndex + 1}/${thumbnails.size}",
                                color = SurfaceWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Thumbnails row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    thumbnails.forEachIndexed { index, url ->
                        val isSelected = selectedImageIndex == index
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NavyBlue else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clickable { selectedImageIndex = index }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val localRes = DemoCatalog.getLocalDrawableRes(title, colorSpec)
                                val context = LocalContext.current
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(url)
                                        .crossfade(true)
                                        .placeholder(localRes)
                                        .error(localRes)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                // If index == 2 (Box photo), show green checkmark
                                if (index == 2) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.BottomEnd)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(SuccessGreen),
                                        contentAlignment = Alignment.Center
                                    ) {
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

            Spacer(modifier = Modifier.height(16.dp))

            // Title & Specs
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuccessBadgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Grade A • Like New", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftBluePill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.BatteryStd, contentDescription = null, tint = SoftBlueText, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("98% Battery Health", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SoftBlueText)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    colorSpec,
                    fontSize = 13.sp,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Lender Profile Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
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
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(NavyBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "VS",
                                    color = SurfaceWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(SuccessGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    "Vikramaditya S.",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    "42 successful rentals • 100% on-time returns",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Bandra West, Mumbai (1.8 km away)", fontSize = 11.sp, color = TextMuted)
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = AlertDark, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("4.9", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextDark)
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
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Escrow Backed & Box Verified", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SoftBluePill
                        ) {
                            Text("Verified Host", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Algorithmic Rate Calculation Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Calculate, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Algorithmic Rate Calculation", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                            Text("Dynamic Deprec.", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Base Monthly Rent", fontSize = 13.sp, color = TextMuted)
                        Text("₹${baseRent.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Hardware Age", fontSize = 13.sp, color = TextMuted)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = TextSubtle, modifier = Modifier.size(12.dp))
                        }
                        Text("10 Mos (Since Retail Activation)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Age Discount (Age > 8 mos)", fontSize = 13.sp, color = TextMuted)
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(shape = RoundedCornerShape(6.dp), color = SuccessBadgeBg) {
                                Text("-30%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                        Text("-₹${discountAmount.toInt()}/mo", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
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
                            Text("₹${monthlyRent.toInt()}/month", fontSize = 18.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = SoftBluePill) {
                            Text("Rate Locked for 5 Months", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Contract Terms Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Contract Terms", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mandatory 5-Month Lock-in Period banner
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftBluePill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mandatory 5-Month Lock-in Period", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = SurfaceWhite) {
                                    Text("Lender Capital Protection", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandBlue, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Guarantees steady tenure. Early returns convert remaining balance to safe credits.",
                                fontSize = 11.sp,
                                color = TextMuted,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 2 boxes: Refundable Deposit & Post-Rental Buyout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LightBg,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Refundable Deposit", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("₹${deposit.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Held in neutral bank escrow, refunded within 24h of return.", fontSize = 9.sp, color = TextMuted, lineHeight = 12.sp)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LightBg,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ShoppingBag, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Post-Rental Buyout", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("₹${buyout.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("100% of ₹12,250 rental spent credited directly to buyout.", fontSize = 9.sp, color = TextMuted, lineHeight = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Institutional Escrow Assurance Card
            Surface(
                color = SoftBluePill,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Institutional Escrow Assurance", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Protected by Escrow: Payments held securely and settled to the lender on a T+1 schedule after doorstep physical test & IMEI inspection.",
                            fontSize = 11.sp,
                            color = TextMuted,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Delivery Banner
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Inspected Delivery Available Today", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Agent handles on-spot IMEI pairing checklist", fontSize = 10.sp, color = TextMuted)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
