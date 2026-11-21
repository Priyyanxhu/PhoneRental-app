package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*

data class LavaModelCardItem(
    val id: String,
    val name: String,
    val series: String = "",
    val imageRes: Int = R.drawable.phone_placeholder,
    val listingId: String,
    val monthlyRent: Double = 0.0,
    val dailyRent: Double = 0.0,
    val deposit: Double = 0.0,
    val ramOptions: List<String> = emptyList(),
    val storageOptions: List<String> = emptyList(),
    val colorOptions: List<String> = emptyList()
)

@Composable
fun LavaModelsScreen(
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
    var selectedSeries by remember { mutableStateOf("All") }

    val seriesTabs = listOf("All", "Agni Series (Dual AMOLED)", "Blaze Series (Curve)", "Storm Series", "Yuva Series")

    val catalogVersion = DemoCatalog.catalogVersion
    val fallbackLavaModels = remember {
        listOf(
            LavaModelCardItem("lavagni3", "LAVA Agni 3 5G", "Agni Series (Dual AMOLED)", R.drawable.phone_placeholder, "demo-lava-agni-3"),
            LavaModelCardItem("lavagni2", "LAVA Agni 2 5G", "Agni Series (Dual AMOLED)", R.drawable.phone_placeholder, "demo-lava-agni-2"),
            LavaModelCardItem("lavagni", "LAVA Agni 5G", "Agni Series (Dual AMOLED)", R.drawable.phone_placeholder, "demo-lava-agni"),
            LavaModelCardItem("lavblazecurve", "LAVA Blaze Curve 5G", "Blaze Series (Curve)", R.drawable.phone_placeholder, "demo-lava-blaze-curve"),
            LavaModelCardItem("lavblaze3", "LAVA Blaze 3 5G", "Blaze Series (Curve)", R.drawable.phone_placeholder, "demo-lava-blaze-3"),
            LavaModelCardItem("lavblazeduo", "LAVA Blaze Duo 5G", "Blaze Series (Curve)", R.drawable.phone_placeholder, "demo-lava-blaze-duo"),
            LavaModelCardItem("lavblaze2", "LAVA Blaze 2 5G", "Blaze Series (Curve)", R.drawable.phone_placeholder, "demo-lava-blaze-2"),
            LavaModelCardItem("lavblaze", "LAVA Blaze 5G", "Blaze Series (Curve)", R.drawable.phone_placeholder, "demo-lava-blaze-5g"),
            LavaModelCardItem("lavstorm", "LAVA Storm 5G", "Storm Series", R.drawable.phone_placeholder, "demo-lava-storm-5g"),
            LavaModelCardItem("lavstormplay", "LAVA Storm Play 5G", "Storm Series", R.drawable.phone_placeholder, "demo-lava-storm-play"),
            LavaModelCardItem("lavyuva3p", "LAVA Yuva 3 Pro", "Yuva Series", R.drawable.phone_placeholder, "demo-lava-yuva-3-pro"),
            LavaModelCardItem("lavyuva5g", "LAVA Yuva 5G", "Yuva Series", R.drawable.phone_placeholder, "demo-lava-yuva-5g"),
            LavaModelCardItem("lavo2", "LAVA O2", "Yuva Series", R.drawable.phone_placeholder, "demo-lava-o2")
        )
    }

    val lavaModels = remember(catalogVersion) {
        val mappedFallback = fallbackLavaModels.map { f ->
            com.phonerental.app.data.local.DynamicBrandPhoneItem(
                id = f.id,
                brand = "Lava",
                name = f.name,
                imageUrl = "",
                imageRes = f.imageRes,
                listingId = f.listingId
            )
        }
        val liveItems = DemoCatalog.getBrandModels("Lava", mappedFallback)
        liveItems.map { item ->
            val m = item.name.lowercase()
            val ser = when {
                m.contains("agni") -> "Agni Series (Dual AMOLED)"
                m.contains("blaze") -> "Blaze Series (Curve)"
                m.contains("storm") -> "Storm Series"
                else -> "Yuva Series"
            }
            LavaModelCardItem(
                id = item.id,
                name = item.name,
                series = ser,
                imageRes = item.imageRes,
                listingId = item.listingId,
                monthlyRent = item.monthlyRent,
                dailyRent = item.dailyRent,
                deposit = item.deposit,
                ramOptions = item.ramOptions,
                storageOptions = item.storageOptions,
                colorOptions = item.colorOptions
            )
        }
    }

    val filteredModels = remember(searchQuery, selectedSeries, lavaModels) {
        val q = searchQuery.trim().lowercase()
        lavaModels.filter { item ->
            val matchesSearch = q.isBlank() || item.name.lowercase().contains(q)
            val matchesSeries = selectedSeries == "All" || item.series.equals(selectedSeries, ignoreCase = true)
            matchesSearch && matchesSeries
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color(0xFFF8FAFC),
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
                    // Left: Back button + LAVA Badge & Title
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                .background(SurfaceWhite)
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Go Back",
                                tint = Color(0xFF334155),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // LAVA Brand Badge & Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFDC2626)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_brand_lava),
                                    contentDescription = "LAVA",
                                    modifier = Modifier
                                        .size(30.dp)
                                        .padding(2.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Column {
                                Text(
                                    text = "LAVA",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = "Proudly Indian • Agni & Blaze",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }

                    // Right: Notifications Button & JD Profile Avatar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                .background(SurfaceWhite)
                                .clickable { onNotifications() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(20.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-5).dp, y = 5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                                    .border(1.5.dp, SurfaceWhite, CircleShape)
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
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search LAVA Agni 3, Blaze Curve, Storm...",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF94A3B8)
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
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = Color(0xFFDC2626),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    )
                )
            }

            // Series Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    seriesTabs.forEach { series ->
                        val isSelected = selectedSeries == series
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) Color(0xFFDC2626) else SurfaceWhite,
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFFDC2626) else Color(0xFFE2E8F0)),
                            modifier = Modifier.clickable { selectedSeries = series }
                        ) {
                            Text(
                                text = series,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF475569),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // 2-Column Grid
            if (filteredModels.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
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
                                text = "No LAVA models found",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for Agni 3, Blaze Curve, or Storm",
                                fontSize = 13.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredModels.chunked(2)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in 0 until 2) {
                            if (i < rowItems.size) {
                                LavaModelCard(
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
private fun LavaModelCard(
    model: LavaModelCardItem,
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
                    .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                val _version = DemoCatalog.catalogVersion
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("Lava", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("lava", model.name)
                val localRes = DemoCatalog.getLocalDrawableForModel(LocalContext.current, "lava", model.name)
                val imageSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    com.phonerental.app.util.ImageUrlResolver.toHdUrl(dynamicUrl)
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else {
                    DemoCatalog.getServerImageUrl("lava", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageSource)
                        .crossfade(true)
                        .size(coil.size.Size.ORIGINAL)
                        .precision(coil.size.Precision.EXACT)
                        .allowHardware(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_placeholder)
                        .error(if (localRes != 0) localRes else R.drawable.phone_placeholder)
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
                    color = Color(0xFFEA580C) // Lava fiery orange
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

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewLavaModelsScreen() {
    PhoneRentalTheme {
        LavaModelsScreen(
            onBack = {},
            onModelClick = {},
            onNotifications = {},
            onProfile = {},
            onNavigate = {}
        )
    }
}
