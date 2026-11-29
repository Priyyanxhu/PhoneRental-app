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
                id = "a55",
                brand = "Samsung",
                name = "Samsung Galaxy A55 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQPd_8A2pKk1TQmureKV9YnN8OLOYkXS0cmZVeVI58GtA&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-a55-5g"
            ),
            SamsungModelCardItem(
                id = "a57",
                brand = "Samsung",
                name = "Samsung Galaxy A57 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRUStk81uOXkeI0SsXwrjibfQ5bJoMtGqsHKjSW_j-Few&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-a57-5g"
            ),
            SamsungModelCardItem(
                id = "s26u",
                brand = "Samsung",
                name = "Samsung Galaxy S26 Ultra 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-s26-ultra-5g"
            ),
            SamsungModelCardItem(
                id = "s26p",
                brand = "Samsung",
                name = "Samsung Galaxy S26+",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcS9Vt9gxzF1X6mPCP5LyqkNZbDQjdmGyj7Ma5RXcaB8zA&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-s26-plus"
            ),
            SamsungModelCardItem(
                id = "s26",
                brand = "Samsung",
                name = "Samsung Galaxy S26",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTrJls9T5vjdLUQ3QYH5JLZfHNRQuluQ9_I7cPBm6020g&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-s26"
            ),
            SamsungModelCardItem(
                id = "s26fe",
                brand = "Samsung",
                name = "Samsung Galaxy S26 FE",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQIfadiMHZEPpV5abDkltCyCLkC9BnFGjD4GNAJ5Wr25A&s",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-s26-fe"
            ),
            SamsungModelCardItem(
                id = "zflip8",
                brand = "Samsung",
                name = "Samsung Galaxy Z Flip 8 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTnV1jlNFu20vOKrjT42J5gi2LflIX_UnYFwBycM5KuBA&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-z-flip-8-5g"
            ),
            SamsungModelCardItem(
                id = "zfold8",
                brand = "Samsung",
                name = "Samsung Galaxy Z Fold 8 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSskAZXMiwLx6p5-ODXPjhJEbMipBg9I_W6VqlYVv2o5g&s",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-z-fold-8-5g"
            ),
            SamsungModelCardItem(
                id = "zfold8u",
                brand = "Samsung",
                name = "Samsung Galaxy Z Fold 8 Ultra 5G",
                imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTJ6iD6aiGK07o8HJcU05nC_QYEX7x1quRYzghK_cmYrA&s=10",
                imageRes = R.drawable.phone_placeholder,
                listingId = "device-samsung-galaxy-z-fold-8-ultra-5g"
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
                val catalogVersion = DemoCatalog.catalogVersion
                val localRes = remember(model.name, model.imageRes) {
                    if (model.imageRes != 0 && model.imageRes != R.drawable.phone_placeholder) {
                        model.imageRes
                    } else {
                        DemoCatalog.getLocalDrawableForModel(context, "samsung", model.name)
                    }
                }
                val imageSource = remember(model.name, model.imageUrl, catalogVersion) {
                    DemoCatalog.resolveCardImageSource(context, "Samsung", model.name, model.imageUrl)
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
        }
    }
}
