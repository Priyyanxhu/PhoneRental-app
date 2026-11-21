package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DynamicBrandPhoneItem
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*

typealias XiaomiModelCardItem = DynamicBrandPhoneItem

@Composable
fun XiaomiModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    LaunchedEffect(Unit) {
        DemoCatalog.loadCatalogInBackground(force = true)
    }

    var searchQuery by remember { mutableStateOf("") }

    val catalogVersion = DemoCatalog.catalogVersion
    val fallbackXiaomiModels = remember {
        listOf(
            XiaomiModelCardItem(
                id = "mi17",
                brand = "Xiaomi",
                name = "Xiaomi 17",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-xiaomi-17"
            ),
            XiaomiModelCardItem(
                id = "mi17u",
                brand = "Xiaomi",
                name = "Xiaomi 17 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-xiaomi-17-ultra"
            ),
            XiaomiModelCardItem(
                id = "mi17t",
                brand = "Xiaomi",
                name = "Xiaomi 17T",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-xiaomi-17t"
            ),
            XiaomiModelCardItem(
                id = "redmiturbo5",
                brand = "Xiaomi",
                name = "Redmi Turbo 5",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-redmi-turbo-5"
            ),
            XiaomiModelCardItem(
                id = "rn15pp",
                brand = "Xiaomi",
                name = "Redmi Note 15 Pro+ 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-redmi-note15-pro-plus-5g"
            ),
            XiaomiModelCardItem(
                id = "rn15p",
                brand = "Xiaomi",
                name = "Redmi Note 15 Pro 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-redmi-note15-pro-5g"
            ),
            XiaomiModelCardItem(
                id = "rn17pmax",
                brand = "Xiaomi",
                name = "Redmi Note 17 Pro Max 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-redmi-note17-pro-max-5g"
            ),
            XiaomiModelCardItem(
                id = "rn17p",
                brand = "Xiaomi",
                name = "Redmi Note 17 Pro 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-redmi-note17-pro-5g"
            ),
            XiaomiModelCardItem(
                id = "mi15p",
                brand = "Xiaomi",
                name = "Xiaomi 15 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-mi15p"
            ),
            XiaomiModelCardItem(
                id = "xm15",
                brand = "Xiaomi",
                name = "Xiaomi 15",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-xm15"
            ),
            XiaomiModelCardItem(
                id = "mi14u",
                brand = "Xiaomi",
                name = "Xiaomi 14 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-xiaomi-14u"
            ),
            XiaomiModelCardItem(
                id = "mi14",
                brand = "Xiaomi",
                name = "Xiaomi 14",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-xiaomi-14"
            ),
            XiaomiModelCardItem(
                id = "mi14civi",
                brand = "Xiaomi",
                name = "Xiaomi 14 Civi",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-xiaomi-14civi"
            ),
            XiaomiModelCardItem(
                id = "rn14p",
                brand = "Xiaomi",
                name = "Redmi Note 14 Pro+",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-redmi-note14p"
            )
        )
    }

    val xiaomiModels = remember(catalogVersion) {
        DemoCatalog.getBrandModels("Xiaomi", fallbackXiaomiModels)
    }

    val filteredModels = remember(searchQuery, xiaomiModels) {
        if (searchQuery.isBlank()) {
            xiaomiModels
        } else {
            val q = searchQuery.trim().lowercase()
            xiaomiModels.filter { it.name.lowercase().contains(q) }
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
                    // Left: Back button + Xiaomi Orange "mi" Badge + Title & Subtitle
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Xiaomi Orange "mi" Badge
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF6900)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "mi",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "Xiaomi",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Leica Optics & Flagships",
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
            // 1. Structured Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search Xiaomi model, series, specs...",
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

            // 2. 2-Column Grid of Xiaomi / Redmi Models
            items(filteredModels.chunked(2)) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 0 until 2) {
                        if (i < rowItems.size) {
                            XiaomiModelCard(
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
private fun XiaomiModelCard(
    model: XiaomiModelCardItem,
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
            // Rounded Image Box with real Xiaomi device photo & hardware fallback
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val _version = DemoCatalog.catalogVersion
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("Xiaomi", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("xiaomi", model.name)
                val localRes = DemoCatalog.getLocalDrawableForModel(context, "xiaomi", model.name)
                val imageSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    com.phonerental.app.util.ImageUrlResolver.resolve(dynamicUrl)
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else {
                    DemoCatalog.getServerImageUrl("xiaomi", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageSource)
                        .crossfade(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_xiaomi)
                        .error(if (localRes != 0) localRes else R.drawable.phone_xiaomi)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = model.name,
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

