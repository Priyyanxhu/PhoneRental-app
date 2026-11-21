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

data class PocoModelCardItem(
    val id: String,
    val name: String,
    val series: String = "",
    val imageRes: Int = R.drawable.phone_poco,
    val listingId: String,
    val monthlyRent: Double = 0.0,
    val dailyRent: Double = 0.0,
    val deposit: Double = 0.0,
    val ramOptions: List<String> = emptyList(),
    val storageOptions: List<String> = emptyList(),
    val colorOptions: List<String> = emptyList()
)

@Composable
fun PocoModelsScreen(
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

    val seriesTabs = listOf("All", "F Series (Flagship)", "X Series (Pro)", "M Series (5G)", "C Series")

    val catalogVersion = DemoCatalog.catalogVersion
    val fallbackPocoModels = remember {
        listOf(
            PocoModelCardItem("pocf6p", "POCO F6 Pro", "F Series (Flagship)", R.drawable.phone_poco, "demo-poco-f6-pro"),
            PocoModelCardItem("pocf6", "POCO F6 5G", "F Series (Flagship)", R.drawable.phone_poco, "demo-poco-f6"),
            PocoModelCardItem("pocf5p", "POCO F5 Pro", "F Series (Flagship)", R.drawable.phone_poco, "demo-poco-f5-pro"),
            PocoModelCardItem("pocf5", "POCO F5 5G", "F Series (Flagship)", R.drawable.phone_poco, "demo-poco-f5"),
            PocoModelCardItem("pocf4gt", "POCO F4 GT", "F Series (Flagship)", R.drawable.phone_poco, "demo-poco-f4-gt"),
            PocoModelCardItem("pocx6p", "POCO X6 Pro 5G", "X Series (Pro)", R.drawable.phone_poco, "demo-poco-x6-pro"),
            PocoModelCardItem("pocx6", "POCO X6 5G", "X Series (Pro)", R.drawable.phone_poco, "demo-poco-x6"),
            PocoModelCardItem("pocx6neo", "POCO X6 Neo 5G", "X Series (Pro)", R.drawable.phone_poco, "demo-poco-x6-neo"),
            PocoModelCardItem("pocx5p", "POCO X5 Pro 5G", "X Series (Pro)", R.drawable.phone_poco, "demo-poco-x5-pro"),
            PocoModelCardItem("pocm6plus", "POCO M6 Plus 5G", "M Series (5G)", R.drawable.phone_poco, "demo-poco-m6-plus"),
            PocoModelCardItem("pocm6p", "POCO M6 Pro 5G", "M Series (5G)", R.drawable.phone_poco, "demo-poco-m6-pro"),
            PocoModelCardItem("pocm6", "POCO M6 5G", "M Series (5G)", R.drawable.phone_poco, "demo-poco-m6"),
            PocoModelCardItem("pocm5", "POCO M5 4G", "M Series (5G)", R.drawable.phone_poco, "demo-poco-m5"),
            PocoModelCardItem("pocc65", "POCO C65", "C Series", R.drawable.phone_poco, "demo-poco-c65"),
            PocoModelCardItem("pocc61", "POCO C61", "C Series", R.drawable.phone_poco, "demo-poco-c61")
        )
    }

    val pocoModels = remember(catalogVersion) {
        val mappedFallback = fallbackPocoModels.map { f ->
            com.phonerental.app.data.local.DynamicBrandPhoneItem(
                id = f.id,
                brand = "POCO",
                name = f.name,
                imageUrl = "",
                imageRes = f.imageRes,
                listingId = f.listingId
            )
        }
        val liveItems = DemoCatalog.getBrandModels("POCO", mappedFallback)
        liveItems.map { item ->
            val m = item.name.lowercase()
            val ser = when {
                m.contains(" f") || m.startsWith("f") -> "F Series (Flagship)"
                m.contains(" x") || m.startsWith("x") -> "X Series (Pro)"
                m.contains(" m") || m.startsWith("m") -> "M Series (5G)"
                m.contains(" c") || m.startsWith("c") -> "C Series"
                else -> "F Series (Flagship)"
            }
            PocoModelCardItem(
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

    val filteredModels = remember(searchQuery, selectedSeries, pocoModels) {
        val q = searchQuery.trim().lowercase()
        pocoModels.filter { item ->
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
                    // Left: Back button + POCO Badge & Title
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

                        // POCO Brand Badge & Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFDE00)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_brand_poco),
                                    contentDescription = "POCO",
                                    modifier = Modifier
                                        .size(30.dp)
                                        .padding(2.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Column {
                                Text(
                                    text = "POCO",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = "Extreme Performance Flagships",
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
                            text = "Search POCO F6 Pro, X6, M6...",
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
                        focusedBorderColor = Color(0xFFEAB308),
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
                            color = if (isSelected) Color(0xFFEAB308) else SurfaceWhite,
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFFEAB308) else Color(0xFFE2E8F0)),
                            modifier = Modifier.clickable { selectedSeries = series }
                        ) {
                            Text(
                                text = series,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFF0F172A) else Color(0xFF475569),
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
                                text = "No POCO models found",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for F6, X6 Pro, or M6",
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
                                PocoModelCard(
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
private fun PocoModelCard(
    model: PocoModelCardItem,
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
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("POCO", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("poco", model.name)
                    ?: (if (model.name.startsWith("POCO", ignoreCase = true)) null else DemoCatalog.getDynamicImageUrl("POCO", "POCO ${model.name}"))
                val localRes = DemoCatalog.getLocalDrawableForModel(LocalContext.current, "poco", model.name)
                val imageSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    com.phonerental.app.util.ImageUrlResolver.toHdUrl(dynamicUrl)
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else {
                    DemoCatalog.getServerImageUrl("poco", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageSource)
                        .crossfade(true)
                        .size(coil.size.Size.ORIGINAL)
                        .precision(coil.size.Precision.EXACT)
                        .allowHardware(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_poco)
                        .error(if (localRes != 0) localRes else R.drawable.phone_poco)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val displayTitle = if (model.name.startsWith("POCO", ignoreCase = true)) model.name else "POCO ${model.name}"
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
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFEAB308) // POCO yellow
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
fun PreviewPocoModelsScreen() {
    PhoneRentalTheme {
        PocoModelsScreen(
            onBack = {},
            onModelClick = {},
            onNotifications = {},
            onProfile = {},
            onNavigate = {}
        )
    }
}
