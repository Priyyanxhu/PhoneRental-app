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
import androidx.compose.ui.graphics.Brush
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
import com.phonerental.app.data.local.DynamicBrandPhoneItem
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*

data class NothingModelCardItem(
    val id: String,
    val name: String,
    val series: String = "",
    val imageUrl: String,
    val listingId: String,
    val monthlyRent: Double = 1899.0,
    val dailyRent: Double = 99.0,
    val deposit: Double = 3799.0,
    val ramOptions: List<String> = listOf("8 GB", "12 GB"),
    val storageOptions: List<String> = listOf("128 GB", "256 GB"),
    val colorOptions: List<String> = listOf("Default Color")
)

@Composable
fun NothingModelsScreen(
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

    val catalogVersion = DemoCatalog.catalogVersion
    val seriesTabs = listOf("All", "Phone Number Series", "Phone (a) Series", "CMF by Nothing")

    val fallbackNothingModels = remember {
        listOf(
            NothingModelCardItem("np2", "Nothing Phone (2)", "Phone Number Series", "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop", "demo-2026-np2"),
            NothingModelCardItem("np1", "Nothing Phone (1)", "Phone Number Series", "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop", "demo-nothing-phone-1"),
            NothingModelCardItem("np3", "Nothing Phone (3)", "Phone Number Series", "https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=800&auto=format&fit=crop", "demo-nothing-phone-3"),
            NothingModelCardItem("np2ap", "Nothing Phone (2a) Plus", "Phone (a) Series", "https://images.unsplash.com/photo-1585060544812-6b45742d762f?w=800&auto=format&fit=crop", "demo-2026-np2ap"),
            NothingModelCardItem("np2a", "Nothing Phone (2a)", "Phone (a) Series", "https://images.unsplash.com/photo-1565849904461-04a58ad377e0?w=800&auto=format&fit=crop", "demo-nothing-phone-2a"),
            NothingModelCardItem("np4a", "Nothing Phone (4a)", "Phone (a) Series", "https://images.unsplash.com/photo-1580910051074-3eb694886505?w=800&auto=format&fit=crop", "demo-nothing-4a"),
            NothingModelCardItem("np4ap", "Nothing Phone (4a) Pro", "Phone (a) Series", "https://images.unsplash.com/photo-1546868871-7041f2a55e12?w=800&auto=format&fit=crop", "demo-nothing-4a-pro"),
            NothingModelCardItem("np4b", "Nothing Phone (4b)", "Phone (a) Series", "https://images.unsplash.com/photo-1601784551446-20c9e07cdbdb?w=800&auto=format&fit=crop", "demo-nothing-4b"),
            NothingModelCardItem("cmfp1", "CMF Phone 1 by Nothing", "CMF by Nothing", "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop", "demo-cmf-phone-1"),
            NothingModelCardItem("cmfp2", "CMF Phone 2 by Nothing", "CMF by Nothing", "https://images.unsplash.com/photo-1574944985070-8f3ebc6b79d2?w=800&auto=format&fit=crop", "demo-cmf-phone-2"),
            NothingModelCardItem("cmfp1lite", "CMF Phone 1 Lite", "CMF by Nothing", "https://images.unsplash.com/photo-1615130632666-5d0bfd95e037?w=800&auto=format&fit=crop", "demo-cmf-phone-1-lite")
        )
    }

    val nothingModels = remember(catalogVersion) {
        val mappedFallback = fallbackNothingModels.map { f ->
            DynamicBrandPhoneItem(
                id = f.id,
                brand = "Nothing",
                name = f.name,
                imageUrl = f.imageUrl,
                imageRes = R.drawable.phone_nothing,
                listingId = f.listingId
            )
        }
        val liveItems = DemoCatalog.getBrandModels("Nothing", mappedFallback)
        liveItems.map { item ->
            val m = item.name.lowercase()
            val ser = when {
                m.contains("cmf") -> "CMF by Nothing"
                m.contains("(a)") || m.contains(" 4a") || m.contains(" 2a") || m.contains(" 4b") -> "Phone (a) Series"
                else -> "Phone Number Series"
            }
            NothingModelCardItem(
                id = item.id,
                name = item.name,
                series = ser,
                imageUrl = item.imageUrl,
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

    val filteredModels = remember(searchQuery, selectedSeries, nothingModels) {
        val q = searchQuery.trim().lowercase()
        nothingModels.filter { item ->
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
                    // Left: Back button + Nothing Badge & Title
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

                        // Nothing Brand Badge & Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_brand_nothing),
                                    contentDescription = "Nothing",
                                    modifier = Modifier
                                        .size(30.dp)
                                        .padding(2.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Column {
                                Text(
                                    text = "Nothing",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = "Glyph Interface & Clean OS",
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
                            text = "Search Nothing Phone (2), (2a), CMF...",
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
                        focusedBorderColor = Color(0xFF0F172A),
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
                            color = if (isSelected) Color(0xFF0F172A) else SurfaceWhite,
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)),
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
                                text = "No Nothing models found",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for Phone (2), (2a), or CMF",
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
                                NothingModelCard(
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
private fun NothingModelCard(
    model: NothingModelCardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val _version = DemoCatalog.catalogVersion
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("Nothing", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("nothing", model.name)
                val localRes = DemoCatalog.getLocalDrawableForModel(LocalContext.current, "nothing", model.name)
                val imageSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    com.phonerental.app.util.ImageUrlResolver.toHdUrl(dynamicUrl)
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else {
                    DemoCatalog.getServerImageUrl("nothing", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageSource)
                        .crossfade(true)
                        .size(coil.size.Size.ORIGINAL)
                        .precision(coil.size.Precision.EXACT)
                        .allowHardware(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_nothing)
                        .error(if (localRes != 0) localRes else R.drawable.phone_nothing)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val displayTitle = if (model.name.startsWith("Nothing", ignoreCase = true) || model.name.startsWith("CMF", ignoreCase = true)) model.name else "Nothing ${model.name}"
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
                    color = Color(0xFF0F172A)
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

@Composable
private fun NothingRealPhoneDisplay(modelName: String, imageUrl: String) {
    val m = modelName.lowercase()
    val (screenGradient, cameraAlignment) = when {
        m.contains("phone (1)") || (m.contains("phone 1") && !m.contains("cmf")) ->
            listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0), Color(0xFFFFFFFF)) to Alignment.TopStart
        m.contains("phone (2a) plus") ->
            listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("phone (2a)") ->
            listOf(Color(0xFFA7F3D0), Color(0xFFECFDF5), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("phone (2)") ->
            listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("phone (3)") ->
            listOf(Color(0xFF99F6E4), Color(0xFFF0FDFA), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("phone (4a) pro") ->
            listOf(Color(0xFFE9D5FF), Color(0xFFF3E8FF), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("phone (4a)") ->
            listOf(Color(0xFF6EE7B7), Color(0xFFD1FAE5), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("phone (4b)") ->
            listOf(Color(0xFFFDE68A), Color(0xFFFEF3C7), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("cmf phone 1") ->
            listOf(Color(0xFFFDBA74), Color(0xFFFFEDD5), Color(0xFFFFFFFF)) to Alignment.TopCenter
        m.contains("cmf phone 2") ->
            listOf(Color(0xFF5EEAD4), Color(0xFFCCFBF1), Color(0xFFFFFFFF)) to Alignment.TopCenter
        else ->
            listOf(Color(0xFFBAE6FD), Color(0xFFF8FAFC), Color(0xFFFFFFFF)) to Alignment.TopCenter
    }

    // Outer Smartphone Body Frame (Isolated Front View)
    Box(
        modifier = Modifier
            .width(58.dp)
            .height(112.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0F172A))
            .border(1.5.dp, Color(0xFF0F172A), RoundedCornerShape(12.dp))
            .padding(2.5.dp),
        contentAlignment = Alignment.Center
    ) {
        // Inner Display Screen with Light Gradient Wallpaper
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(screenGradient))
                .border(0.5.dp, Color(0xFF94A3B8), RoundedCornerShape(9.dp))
        ) {
            // Real Front View Image
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .crossfade(true)
                    .placeholder(R.drawable.phone_nothing)
                    .error(R.drawable.phone_nothing)
                    .build(),
                contentDescription = modelName,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp),
                contentScale = ContentScale.Fit
            )

            // Front Camera Punch Hole Lens (Clearly Visible on Top of Display)
            Box(
                modifier = Modifier
                    .align(cameraAlignment)
                    .padding(top = 4.dp, start = if (cameraAlignment == Alignment.TopStart) 6.dp else 0.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F172A))
                    .border(0.8.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            )

            // Bottom Speaker Line
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .width(16.dp)
                    .height(1.5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color(0xFF0F172A).copy(alpha = 0.4f))
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewNothingModelsScreen() {
    PhoneRentalTheme {
        NothingModelsScreen(
            onBack = {},
            onModelClick = {},
            onNotifications = {},
            onProfile = {},
            onNavigate = {}
        )
    }
}
