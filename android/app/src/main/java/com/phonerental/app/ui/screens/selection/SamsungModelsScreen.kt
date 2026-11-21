package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DynamicBrandPhoneItem
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.ImageUrlResolver

typealias SamsungModelCardItem = DynamicBrandPhoneItem

@Composable
fun SamsungModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        DemoCatalog.loadCatalogInBackground(force = true)
    }

    val catalogVersion = DemoCatalog.catalogVersion
    val fallbackSamsungModels = remember {
        listOf(
            SamsungModelCardItem(
                id = "galaxy_sig",
                brand = "Samsung",
                name = "Samsung Galaxy Signature",
                imageRes = R.drawable.phone_samsung,
                listingId = "demo-samsung-signature"
            ),
            SamsungModelCardItem(
                id = "s26u",
                name = "Samsung Galaxy S26 Ultra",
                imageRes = R.drawable.phone_samsung_s26_ultra,
                listingId = "demo-samsung-s26u"
            ),
            SamsungModelCardItem(
                id = "s26p",
                name = "Samsung Galaxy S26+",
                imageRes = R.drawable.phone_samsung_s26_plus,
                listingId = "demo-samsung-s26_plus"
            ),
            SamsungModelCardItem(
                id = "s26",
                name = "Samsung Galaxy S26",
                imageRes = R.drawable.phone_samsung_s26,
                listingId = "demo-samsung-s26"
            ),
            SamsungModelCardItem(
                id = "s26fe",
                name = "Samsung Galaxy S26 FE",
                imageRes = R.drawable.phone_samsung_s26_fe,
                listingId = "demo-samsung-s26-fe"
            ),
            SamsungModelCardItem(
                id = "s25u",
                name = "Samsung Galaxy S25 Ultra",
                imageRes = R.drawable.phone_samsung_s25u,
                listingId = "demo-2026-s25u"
            ),
            SamsungModelCardItem(
                id = "s25p",
                name = "Samsung Galaxy S25+",
                imageRes = R.drawable.phone_samsung_s25plus,
                listingId = "demo-2026-s25p"
            ),
            SamsungModelCardItem(
                id = "s25",
                name = "Samsung Galaxy S25",
                imageRes = R.drawable.phone_samsung_s25,
                listingId = "demo-2026-s25"
            ),
            SamsungModelCardItem(
                id = "s24u",
                name = "Samsung Galaxy S24 Ultra",
                imageRes = R.drawable.phone_samsung_s24u,
                listingId = "demo-samsung-s24u"
            ),
            SamsungModelCardItem(
                id = "s24fe",
                name = "Samsung Galaxy S24 FE",
                imageRes = R.drawable.phone_samsung_s24fe,
                listingId = "demo-2026-s24fe"
            ),
            SamsungModelCardItem(
                id = "zfold8u",
                name = "Samsung Galaxy Z Fold8 Ultra",
                imageRes = R.drawable.phone_samsung_z_fold8_ultra,
                listingId = "demo-samsung-zfold8u"
            ),
            SamsungModelCardItem(
                id = "zfold8",
                name = "Samsung Galaxy Z Fold8",
                imageRes = R.drawable.phone_samsung_z_fold8,
                listingId = "demo-samsung-zfold8"
            ),
            SamsungModelCardItem(
                id = "zflip8",
                name = "Samsung Galaxy Z Flip8",
                imageRes = R.drawable.phone_samsung_z_flip8,
                listingId = "demo-samsung-zflip8"
            ),
            SamsungModelCardItem(
                id = "zfold7",
                name = "Samsung Galaxy Z Fold 7",
                imageRes = R.drawable.phone_samsung_z_fold7,
                listingId = "demo-samsung-zfold7"
            ),
            SamsungModelCardItem(
                id = "zflip7",
                name = "Samsung Galaxy Z Flip 7 5G",
                imageRes = R.drawable.phone_samsung_z_flip7,
                listingId = "demo-samsung-zflip7"
            ),
            SamsungModelCardItem(
                id = "zfold6",
                name = "Samsung Galaxy Z Fold 6",
                imageRes = R.drawable.phone_samsung_zfold6,
                listingId = "demo-2026-zfold6"
            ),
            SamsungModelCardItem(
                id = "zflip6",
                name = "Samsung Galaxy Z Flip 6",
                imageRes = R.drawable.phone_samsung_zflip6,
                listingId = "demo-samsung-zflip6"
            ),
            SamsungModelCardItem(
                id = "a57",
                name = "Samsung Galaxy A57 5G",
                imageRes = R.drawable.phone_samsung_a57_5g,
                listingId = "demo-samsung-a57-5g"
            ),
            SamsungModelCardItem(
                id = "a37",
                name = "Samsung Galaxy A37 5G",
                imageRes = R.drawable.phone_samsung_a37_5g,
                listingId = "demo-samsung-a37-5g"
            ),
            SamsungModelCardItem(
                id = "a27",
                name = "Samsung Galaxy A27 5G",
                imageRes = R.drawable.phone_samsung_a27_5g,
                listingId = "demo-samsung-a27-5g"
            ),
            SamsungModelCardItem(
                id = "m47",
                name = "Samsung Galaxy M47 5G",
                imageRes = R.drawable.phone_samsung_m47_5g,
                listingId = "demo-samsung-m47-5g"
            ),
            SamsungModelCardItem(
                id = "f70p",
                name = "Samsung Galaxy F70 Pro 5G",
                imageRes = R.drawable.phone_samsung_f70_pro_5g,
                listingId = "demo-samsung-f70-pro-5g"
            ),
            SamsungModelCardItem(
                id = "a55",
                name = "Samsung Galaxy A55 5G",
                imageRes = R.drawable.phone_samsung_a55,
                listingId = "demo-samsung-a55"
            )
        )
    }

    val samsungModels = remember(catalogVersion) {
        DemoCatalog.getBrandModels("Samsung", fallbackSamsungModels)
    }

    val filteredModels = remember(searchQuery, samsungModels) {
        if (searchQuery.isBlank()) {
            samsungModels
        } else {
            val q = searchQuery.trim().lowercase()
            samsungModels.filter { it.name.lowercase().contains(q) }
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
                    // Left: Back button + Samsung Badge + Title & Subtitle
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Samsung Blue Badge
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0C2340)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_brand_samsung),
                                contentDescription = "Samsung",
                                tint = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "Samsung",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Galaxy S, Z & A Series",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    // Right: Notification Bell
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
        containerColor = LightBg
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Structured Search Bar (Matching Xiaomi catalog UI)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search Galaxy model, series, specs...",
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
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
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
                        }
                    } else null,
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

            // 2. 2-Column Grid of Samsung Galaxy Models (Matching Xiaomi catalog UI)
            items(filteredModels.chunked(2)) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 0 until 2) {
                        if (i < rowItems.size) {
                            SamsungModelCard(
                                model = rowItems[i],
                                modifier = Modifier.weight(1f),
                                onClick = { onModelClick(rowItems[i].name) }
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SamsungModelCard(
    model: SamsungModelCardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Rounded Image Box with real Galaxy device photo & hardware fallback
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val _version = DemoCatalog.catalogVersion
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("Samsung", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("samsung", model.name)
                    ?: model.imageUrl?.takeIf { it.isNotBlank() }
                val localRes = if (model.imageRes != 0 && model.imageRes != R.drawable.phone_placeholder) {
                    model.imageRes
                } else {
                    DemoCatalog.getLocalDrawableForModel(context, "samsung", model.name)
                }
                val rawSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    dynamicUrl
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else {
                    DemoCatalog.getServerImageUrl("samsung", model.name)
                }
                val imageSource: Any = if (rawSource is String) {
                    ImageUrlResolver.toHdUrl(rawSource)
                } else {
                    rawSource
                }

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageSource)
                        .crossfade(true)
                        .size(Size.ORIGINAL)
                        .precision(Precision.EXACT)
                        .allowHardware(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_samsung)
                        .error(if (localRes != 0) localRes else R.drawable.phone_samsung)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val displayTitle = if (model.name.startsWith("Samsung", ignoreCase = true)) model.name else "Samsung ${model.name}"
            Text(
                text = displayTitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Dynamic Live Price Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₹${model.monthlyRent.toInt()}/mo",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryNavy
                )
                Text(
                    text = "Dep ₹${model.deposit.toInt()}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            // RAM & Storage Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val ram = model.ramOptions.firstOrNull() ?: "8 GB"
                val storage = model.storageOptions.firstOrNull() ?: "128 GB"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = ram,
                        fontSize = 9.sp,
                        color = Color(0xFF475569),
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = storage,
                        fontSize = 9.sp,
                        color = Color(0xFF475569),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
