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
                id = "mi17u",
                brand = "Xiaomi",
                name = "Xiaomi 17 Ultra 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcToVo3xMA4X0KSrN3-ZeJQ7aJrUNds-CQO-xA8VBFLU4Q&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "10c851c4-fd8e-4c88-b8d1-ddfac67cba54"
            ),
            XiaomiModelCardItem(
                id = "mi17ai",
                brand = "Xiaomi",
                name = "Xiaomi 17 AI 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTFhLiauPZ84ioSzZM5Ayy1oHMhFNSlmSXL7D86eUU76g&s",
                imageRes = R.drawable.phone_placeholder,
                listingId = "abe980f7-762e-4b1b-b213-4ccac71b1ee7"
            ),
            XiaomiModelCardItem(
                id = "mi17t",
                brand = "Xiaomi",
                name = "Xiaomi 17T 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTiRaDF2tVeo4rNCVqHvpSMaJbl08sgygCzSvoEwyerow&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "0c27388a-2913-4fc2-887c-3a69f7449287"
            ),
            XiaomiModelCardItem(
                id = "redmiturbo5",
                brand = "Xiaomi",
                name = "Redmi Turbo 5",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRXv9IK4GzWGIZXP-5wmSGVvorhercHXuBSWNo2cctOYA&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "47eda19d-1b4a-4016-a7f4-8b0abca9a01c"
            ),
            XiaomiModelCardItem(
                id = "rn15pp",
                brand = "Xiaomi",
                name = "Redmi Note 15 Pro+ 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRorZj3LsITM7kxxl9Mz8kg1hA7U84IlOIYaBie6hz9aQ&s",
                imageRes = R.drawable.phone_placeholder,
                listingId = "f673cb6f-677b-495b-8c5b-7c6c15f1c510"
            ),
            XiaomiModelCardItem(
                id = "rn17p",
                brand = "Xiaomi",
                name = "Redmi Note 17 Pro 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSrvDi8zhwQO0WlsAgVfSUIo8rYxcTV4qaj-wv-WzBFRg&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "a21b7509-30d5-477d-b0cd-e1c3de6433de"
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
                val catalogVersion = DemoCatalog.catalogVersion
                val localRes = remember(model.name) {
                    DemoCatalog.getLocalDrawableForModel(context, "xiaomi", model.name)
                }
                val imageSource = remember(model.name, model.imageUrl, catalogVersion) {
                    DemoCatalog.resolveCardImageSource(context, "Xiaomi", model.name, model.imageUrl)
                }
                val imageRequest = remember(imageSource, localRes) {
                    val fallback = if (localRes != 0) localRes else R.drawable.phone_placeholder
                    ImageRequest.Builder(context)
                        .data(imageSource)
                        .size(420)
                        .crossfade(100)
                        .allowHardware(true)
                        .allowRgb565(true)
                        .placeholder(fallback)
                        .error(fallback)
                        .build()
                }

                AsyncImage(
                    model = imageRequest,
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
        }
    }
}

