package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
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
import com.phonerental.app.ui.theme.PhoneRentalTheme

data class OppoModelCardItem(
    val id: String,
    val name: String,
    val series: String = "all",
    val imageUrl: String = "",
    val imageRes: Int = R.drawable.phone_oppo,
    val listingId: String,
    val monthlyRent: Double = 0.0,
    val dailyRent: Double = 0.0,
    val deposit: Double = 0.0,
    val ramOptions: List<String> = emptyList(),
    val storageOptions: List<String> = emptyList(),
    val colorOptions: List<String> = emptyList()
)

private val OppoGreenPrimary = Color(0xFF006948)
private val OppoSurfaceBackground = Color(0xFFFFFFFF)
private val OppoSurfaceLow = Color(0xFFEFF4FF)
private val OppoTextDark = Color(0xFF0B1C30)
private val OppoTextMuted = Color(0xFF64748B)

@Composable
fun OppoModelsScreen(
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
    var selectedSeries by remember { mutableStateOf("all") }

    // Exactly all 11 Oppo models matching the catalog specification
    val fallbackOppoModels = remember {
        listOf(
            OppoModelCardItem(
                id = "fx10pm",
                name = "Oppo Find X10 pro max 5G",
                series = "find",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRa57Vs8V4m2Lc6wu7zW--YEyTkxs6tQpFHu_PVhdrtWA&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-find-x10-pro-max-5g"
            ),
            OppoModelCardItem(
                id = "fx9u",
                name = "Oppo Find X9 Ultra",
                series = "find",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTAaEL3mCKYHeMMCZq4Z6LjXbhZ2kNU8vpWUmDDK5YH1g&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-find-x9-ultra"
            ),
            OppoModelCardItem(
                id = "fx10",
                name = "Oppo Find X10 5G",
                series = "find",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSIe9psX67QNbY6m1WB1GIKRcjh9KTBKNWIHlLRQmN2JQ&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-find-x10-5g"
            ),
            OppoModelCardItem(
                id = "fx9s",
                name = "Oppo Find X9s",
                series = "find",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRkAqqJVq0xlDqMz49WeZxo_DAJu09nIwgsI5mXkCf-4g&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-find-x9s"
            ),
            OppoModelCardItem(
                id = "rn15p",
                name = "Oppo Reno 15 pro 5G",
                series = "reno",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTqa073_q4KvKdFxw087qgRyuul8jLCD-nTmsOd9DS1Gw&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-reno-15-pro-5g"
            ),
            OppoModelCardItem(
                id = "rn16",
                name = "Oppo Reno 16 5G",
                series = "reno",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_X77NIuotAY63Obwqc1JGUCIk3DGpfxD9SR0elqoXcA&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-reno-16-5g"
            ),
            OppoModelCardItem(
                id = "rn16c",
                name = "Oppo Reno 16 C 5G",
                series = "reno",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUt6LDIhhqxON7klqynfP-g55sQ4RXliqzWOmC5Gvq_w&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-reno-16-c-5g"
            ),
            OppoModelCardItem(
                id = "rn15",
                name = "Oppo Reno 15 5G",
                series = "reno",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR3H2PbSoagR7q0WdzODT67AhaWle4F9ZztVBErgdUwbQ&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-reno-15-5g"
            ),
            OppoModelCardItem(
                id = "f35p",
                name = "Oppo F35 pro 5G",
                series = "f",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQgkX56ALlnB-TYbTwrvXCa8X5J7hfFt4TnJFO3uWAtWQ&s",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-f35-pro-5g"
            ),
            OppoModelCardItem(
                id = "f35",
                name = "Oppo F35 5G",
                series = "f",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSE-zry0ozAdkLNMDYQEk9258w63KFakH75UBDHxTepQA&s",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-f35-5g"
            ),
            OppoModelCardItem(
                id = "k14p",
                name = "Oppo K14 plus 5G",
                series = "k",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0CZBKrbqdySZ6a4jtViaAZ1OcSDk86H9OLD3TOiXDrQ&s=10",
                imageRes = R.drawable.phone_oppo,
                listingId = "device-oppo-oppo-k14-plus-5g"
            )
        )
    }

    val catalogVersion = DemoCatalog.catalogVersion
    val oppoModels = remember(catalogVersion) {
        val mappedFallback = fallbackOppoModels.map { f ->
            com.phonerental.app.data.local.DynamicBrandPhoneItem(
                id = f.id,
                brand = "Oppo",
                name = f.name,
                imageUrl = f.imageUrl,
                imageRes = f.imageRes,
                listingId = f.listingId
            )
        }
        val liveItems = DemoCatalog.getBrandModels("Oppo", mappedFallback)
        liveItems.map { item ->
            val m = item.name.lowercase()
            val ser = when {
                m.contains("find") -> "find"
                m.contains("reno") -> "reno"
                m.contains(" k") || m.startsWith("k") -> "k"
                m.contains(" f") || m.startsWith("f") -> "f"
                else -> "find"
            }
            OppoModelCardItem(
                id = item.id,
                name = item.name,
                series = ser,
                imageUrl = item.imageUrl,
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

    val filteredModels = remember(searchQuery, selectedSeries, oppoModels) {
        val q = searchQuery.trim().lowercase()
        oppoModels.filter { model ->
            val matchesSeries = (selectedSeries == "all") || (model.series == selectedSeries)
            val matchesQuery = q.isEmpty() || model.name.lowercase().contains(q)
            matchesSeries && matchesQuery
        }
    }

    val seriesTabs = remember {
        listOf(
            "all" to "All Models",
            "find" to "Find Series",
            "reno" to "Reno Series",
            "f" to "F Series",
            "k" to "K Series"
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = OppoSurfaceBackground,
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    // Header Bar (h-16 px-4 flex items-center justify-between)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onBack() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Go back",
                                    tint = OppoTextDark,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Text(
                                text = "Explore",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OppoTextDark,
                                letterSpacing = (-0.2).sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onNotifications() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color(0xFF3D4A42),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Search & Series Filters
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Structured Search Bar
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = OppoSurfaceBackground,
                            border = BorderStroke(
                                1.dp,
                                if (searchQuery.isNotEmpty()) OppoGreenPrimary.copy(alpha = 0.55f)
                                else Color(0xFFE2E8F0)
                            ),
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(OppoGreenPrimary.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Search,
                                        contentDescription = "Search",
                                        tint = OppoGreenPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.weight(1f),
                                    textStyle = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = OppoTextDark
                                    ),
                                    singleLine = true,
                                    decorationBox = { innerTextField ->
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search Oppo models, series or specs...",
                                                fontSize = 13.5.sp,
                                                color = Color(0xFF6D7A72),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                )

                                if (searchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(OppoSurfaceLow)
                                            .clickable { searchQuery = "" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = OppoTextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Series Quick Filter Floating Cards
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(seriesTabs) { (seriesKey, seriesLabel) ->
                                val isSelected = selectedSeries == seriesKey
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) OppoGreenPrimary else Color.White,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) OppoGreenPrimary else Color(0xFFE2E8F0)
                                    ),
                                    shadowElevation = if (isSelected) 4.dp else 2.dp,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clickable { selectedSeries = seriesKey }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = seriesLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else OppoTextDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = OppoSurfaceBackground,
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
                    // Explore (Active Emerald Green)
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
                            tint = OppoGreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Explore",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OppoGreenPrimary
                        )
                    }

                    // Devices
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
                            tint = Color(0xFF3D4A42),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Devices",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF3D4A42)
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
                            tint = Color(0xFF3D4A42),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Profile",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF3D4A42)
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(OppoSurfaceLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = null,
                                tint = Color(0xFF6D7A72),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "No Oppo models found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OppoTextDark
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "We couldn't find any phone matching your search. Try checking for typos or clear filters.",
                            fontSize = 12.sp,
                            color = Color(0xFF3D4A42),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 280.dp)
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                searchQuery = ""
                                selectedSeries = "all"
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OppoGreenPrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "View All Devices",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                // Device Catalog 2-Column Grid (grid grid-cols-2 gap-3.5)
                items(filteredModels.chunked(2)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (i in 0 until 2) {
                            if (i < rowItems.size) {
                                OppoModelCard(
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
private fun OppoModelCard(
    model: OppoModelCardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // w-full h-40 flex items-center justify-center overflow-hidden mb-3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val catalogVersion = DemoCatalog.catalogVersion
                val localRes = remember(model.name) {
                    DemoCatalog.getLocalDrawableForModel(context, "oppo", model.name)
                }
                val imageSource = remember(model.name, model.imageUrl, catalogVersion) {
                    DemoCatalog.resolveCardImageSource(
                        context,
                        "Oppo",
                        model.name,
                        model.imageUrl.takeIf { it.isNotBlank() && !it.contains("googleusercontent") }
                    )
                }
                val imageRequest = remember(imageSource, localRes) {
                    val fallback = if (localRes != 0) localRes else R.drawable.phone_oppo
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

            // text-sm font-semibold text-gray-900 truncate
            Text(
                text = model.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827),
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewOppoModelsScreen() {
    PhoneRentalTheme {
        OppoModelsScreen(
            onBack = {},
            onModelClick = {},
            onNotifications = {},
            onProfile = {},
            onNavigate = {}
        )
    }
}
