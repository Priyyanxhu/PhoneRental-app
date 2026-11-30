package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DynamicBrandPhoneItem
import com.phonerental.app.ui.theme.PhoneRentalTheme

typealias VivoModelCardItem = DynamicBrandPhoneItem

private val VivoEmeraldPrimary = Color(0xFF006948)
private val VivoEmeraldLight = Color(0x1A006948) // primary/10

@Composable
fun VivoModelsScreen(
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
    val fallbackVivoModels = remember {
        listOf(
            VivoModelCardItem(
                id = "vx300u",
                brand = "Vivo",
                name = "Vivo X300 ultra 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10",
                imageRes = R.drawable.phone_vivo,
                listingId = "device-vivo-vivo-x300-ultra-5g"
            ),
            VivoModelCardItem(
                id = "vx300fe",
                brand = "Vivo",
                name = "Vivo X300 FE 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUgU3N0g6LUjXpH4nAWZiyL6KG3BI1jiglv2f88Y7WbA&s=10",
                imageRes = R.drawable.phone_vivo,
                listingId = "device-vivo-vivo-x300-fe-5g"
            ),
            VivoModelCardItem(
                id = "vv80",
                brand = "Vivo",
                name = "Vivo V80 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ8Ai0j_Q4Q_m1R24wblKl56jX8ktk_gsLUpTSQxpgVew&s=10",
                imageRes = R.drawable.phone_vivo,
                listingId = "device-vivo-vivo-v80-5g"
            ),
            VivoModelCardItem(
                id = "vv70e",
                brand = "Vivo",
                name = "Vivo v70 elite 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR-KBw8PCzkCrQAefocbVFNm7o3hkfSEKsWuTfitGRVyQ&s",
                imageRes = R.drawable.phone_vivo,
                listingId = "device-vivo-vivo-v70-elite-5g"
            ),
            VivoModelCardItem(
                id = "vv70fe",
                brand = "Vivo",
                name = "Vivo V70 FE 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTd_9k1eazK0GD63EYO_DZJcmVYZ-UQG5VemiiP_n-FaQ&s=10",
                imageRes = R.drawable.phone_vivo,
                listingId = "device-vivo-vivo-v70-fe-5g"
            ),
            VivoModelCardItem(
                id = "vt5p",
                brand = "Vivo",
                name = "Vivo T5 pro 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSEst15yBAgQqeQwq_MHdnSgmpreFUsS0rwgaaEdD8dzw&s=10",
                imageRes = R.drawable.phone_vivo,
                listingId = "device-vivo-vivo-t5-pro-5g"
            ),
            VivoModelCardItem(
                id = "vt5",
                brand = "Vivo",
                name = "Vivo T5 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTGigbASbQQDtrizOUGP9-8joyOZbbmreEL4vPenNxUlQ&s=10",
                imageRes = R.drawable.phone_vivo,
                listingId = "device-vivo-vivo-t5-5g"
            )
        )
    }

    val vivoModels = remember(catalogVersion) {
        DemoCatalog.getBrandModels("Vivo", fallbackVivoModels)
    }

    val filteredModels = remember(searchQuery, vivoModels) {
        if (searchQuery.isBlank()) {
            vivoModels
        } else {
            val q = searchQuery.trim().lowercase()
            vivoModels.filter { it.name.lowercase().contains(q) }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top Bar: Back button, Title "Vivo Smartphones", Top-right emerald phone icon badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onBack() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Go back",
                                    tint = Color(0xFF334155),
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Text(
                                text = "Vivo Smartphones",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                letterSpacing = (-0.3).sp
                            )
                        }

                        // Emerald rounded icon badge (smartphone)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(VivoEmeraldLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = "Smartphone",
                                tint = VivoEmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Search Bar: rounded-full, border-gray-200, focus primary
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 0.5.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )

                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.weight(1f),
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF1E293B)
                                ),
                                singleLine = true,
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search 7 Vivo models (e.g. X300, V80, T5)...",
                                            fontSize = 13.5.sp,
                                            color = Color(0xFF94A3B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Explore
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onNavigate("browse") },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Explore,
                            contentDescription = "Explore",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Explore",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    // Devices (Active Emerald Green)
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onNavigate("devices") },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Smartphone,
                            contentDescription = "Devices",
                            tint = VivoEmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Devices",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = VivoEmeraldPrimary
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(VivoEmeraldPrimary)
                        )
                    }

                    // Profile
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onProfile() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Profile",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        },
        containerColor = Color.White
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (filteredModels.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Vivo models found",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for X200, V40, or T5",
                                fontSize = 13.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // 2-Column Catalog Grid matching grid grid-cols-2 gap-3.5
                items(filteredModels.chunked(2)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (i in 0 until 2) {
                            if (i < rowItems.size) {
                                VivoModelCard(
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
}

@Composable
private fun VivoModelCard(
    model: VivoModelCardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp), // rounded-2xl
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)), // border-gray-100
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp), // p-3.5
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // w-full h-44 flex items-center justify-center mb-3 overflow-hidden
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val catalogVersion = DemoCatalog.catalogVersion
                val localRes = remember(model.name) {
                    DemoCatalog.getLocalDrawableForModel(context, "vivo", model.name)
                }
                val imageSource = remember(model.name, model.imageUrl, catalogVersion) {
                    DemoCatalog.resolveCardImageSource(
                        context,
                        "Vivo",
                        model.name,
                        model.imageUrl.takeIf { it.isNotBlank() && !it.contains("unsplash") }
                    )
                }
                val imageRequest = remember(imageSource, localRes) {
                    val fallback = if (localRes != 0) localRes else R.drawable.phone_vivo
                    ImageRequest.Builder(context)
                        .data(imageSource)
                        .size(480)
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
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            // font-headline-sm text-sm font-semibold text-slate-800 tracking-tight w-full truncate
            val displayTitle = if (model.name.startsWith("Vivo", ignoreCase = true)) model.name else "Vivo ${model.name}"
            Text(
                text = displayTitle,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewVivoModelsScreen() {
    PhoneRentalTheme {
        VivoModelsScreen(
            onBack = {},
            onModelClick = {},
            onNotifications = {},
            onProfile = {},
            onNavigate = {}
        )
    }
}
