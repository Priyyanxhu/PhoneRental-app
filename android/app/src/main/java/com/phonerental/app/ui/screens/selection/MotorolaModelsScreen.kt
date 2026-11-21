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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*

typealias MotorolaModelCardItem = com.phonerental.app.data.local.DynamicBrandPhoneItem

@Composable
fun MotorolaModelsScreen(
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
    val fallbackMotorolaModels = remember {
        listOf(
            MotorolaModelCardItem(
                id = "motsig",
                brand = "Motorola",
                name = "Motorola Signature",
                imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-motorola-signature"
            ),
            MotorolaModelCardItem(
                id = "motedge70f",
                brand = "Motorola",
                name = "Motorola Edge 70 Fusion",
                imageUrl = "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-motorola-edge-70-fusion"
            ),
            MotorolaModelCardItem(
                id = "motedge70p",
                brand = "Motorola",
                name = "Motorola Edge 70 Pro",
                imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-motorola-edge-70-pro"
            ),
            MotorolaModelCardItem(
                id = "motrzrfold",
                brand = "Motorola",
                name = "Motorola Razr Fold",
                imageUrl = "https://images.unsplash.com/photo-1620907410660-d54e0f7d3b2e?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-motorola-razr-fold"
            ),
            MotorolaModelCardItem(
                id = "motedge70pp",
                brand = "Motorola",
                name = "Motorola Edge 70 Pro+",
                imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-motorola-edge-70-pro-plus"
            ),
            MotorolaModelCardItem(
                id = "motedge70max",
                brand = "Motorola",
                name = "Motorola Edge 70 Max",
                imageUrl = "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-motorola-edge-70-max"
            ),
            MotorolaModelCardItem(
                id = "razr50u",
                brand = "Motorola",
                name = "Motorola Razr 50 Ultra",
                imageUrl = "https://images.unsplash.com/photo-1620907410660-d54e0f7d3b2e?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-motour50"
            ),
            MotorolaModelCardItem(
                id = "razr50",
                brand = "Motorola",
                name = "Motorola Razr 50",
                imageUrl = "https://images.unsplash.com/photo-1620907410660-d54e0f7d3b2e?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-rzr50"
            ),
            MotorolaModelCardItem(
                id = "edge50u",
                brand = "Motorola",
                name = "Motorola Edge 50 Ultra",
                imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-edge50u"
            ),
            MotorolaModelCardItem(
                id = "edge50p",
                brand = "Motorola",
                name = "Motorola Edge 50 Pro",
                imageUrl = "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=600&auto=format&fit=crop",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-edge50p"
            )
        )
    }

    val motorolaModels = remember(catalogVersion) {
        DemoCatalog.getBrandModels("Motorola", fallbackMotorolaModels)
    }

    val filteredModels = remember(searchQuery, motorolaModels) {
        if (searchQuery.isBlank()) {
            motorolaModels
        } else {
            val q = searchQuery.trim().lowercase()
            motorolaModels.filter { it.name.lowercase().contains(q) }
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
                    // Left: Rounded back button + Motorola Pill Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .background(SurfaceWhite)
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Motorola Pill Badge (Matching Stitch Screen)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0F172A)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "M",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "motorola",
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }

                    // Right: Notifications Button + "JD" Avatar Pill
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .background(SurfaceWhite)
                                .clickable { onNotifications() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(20.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-6).dp, y = 6.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreen)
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
                            text = "Search Motorola model, specs, color...",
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

            // 2. 2-Column Grid of Motorola Models
            items(filteredModels.chunked(2)) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 0 until 2) {
                        if (i < rowItems.size) {
                            MotorolaModelCard(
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
private fun MotorolaModelCard(
    model: MotorolaModelCardItem,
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                val _version = DemoCatalog.catalogVersion
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("Motorola", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("motorola", model.name)
                    ?: model.imageUrl.takeIf { it.isNotBlank() && !it.contains("unsplash") }
                val localRes = DemoCatalog.getLocalDrawableForModel(LocalContext.current, "motorola", model.name)
                val imageSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    com.phonerental.app.util.ImageUrlResolver.toHdUrl(dynamicUrl)
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else {
                    DemoCatalog.getServerImageUrl("motorola", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageSource)
                        .crossfade(true)
                        .size(coil.size.Size.ORIGINAL)
                        .precision(coil.size.Precision.EXACT)
                        .allowHardware(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_motorola)
                        .error(if (localRes != 0) localRes else R.drawable.phone_motorola)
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
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0284C7) // Motorola cyan/blue
                )
                Text(
                    text = "Dep ₹${model.deposit.toInt()}",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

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

