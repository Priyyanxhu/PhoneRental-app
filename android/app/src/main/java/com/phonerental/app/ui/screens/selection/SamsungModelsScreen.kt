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
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*

data class SamsungModelCardItem(
    val id: String,
    val name: String,
    val imageRes: Int = R.drawable.phone_samsung,
    val listingId: String
)

@Composable
fun SamsungModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }

    val samsungModels = remember {
        listOf(
            SamsungModelCardItem(
                id = "s26u",
                name = "Galaxy S26 Ultra 5G",
                imageRes = R.drawable.phone_samsung_s26_ultra,
                listingId = "demo-samsung-s26u"
            ),
            SamsungModelCardItem(
                id = "s26p",
                name = "Galaxy S26+",
                imageRes = R.drawable.phone_samsung_s26_plus,
                listingId = "demo-samsung-s26_plus"
            ),
            SamsungModelCardItem(
                id = "s26",
                name = "Galaxy S26",
                imageRes = R.drawable.phone_samsung_s26,
                listingId = "demo-samsung-s26"
            ),
            SamsungModelCardItem(
                id = "zfold7",
                name = "Galaxy Z Fold 7",
                imageRes = R.drawable.phone_samsung_z_fold7,
                listingId = "demo-samsung-zfold7"
            ),
            SamsungModelCardItem(
                id = "zflip7",
                name = "Galaxy Z Flip 7 5G",
                imageRes = R.drawable.phone_samsung_z_flip7,
                listingId = "demo-samsung-zflip7"
            ),
            SamsungModelCardItem(
                id = "s25u",
                name = "Galaxy S25 Ultra",
                imageRes = R.drawable.phone_samsung_s25u,
                listingId = "demo-2026-s25u"
            ),
            SamsungModelCardItem(
                id = "s25p",
                name = "Galaxy S25+",
                imageRes = R.drawable.phone_samsung_s25plus,
                listingId = "demo-2026-s25p"
            ),
            SamsungModelCardItem(
                id = "s25",
                name = "Galaxy S25",
                imageRes = R.drawable.phone_samsung_s25,
                listingId = "demo-2026-s25"
            ),
            SamsungModelCardItem(
                id = "zfold6",
                name = "Galaxy Z Fold 6",
                imageRes = R.drawable.phone_samsung_zfold6,
                listingId = "demo-2026-zfold6"
            ),
            SamsungModelCardItem(
                id = "s24fe",
                name = "Galaxy S24 FE",
                imageRes = R.drawable.phone_samsung_s24fe,
                listingId = "demo-2026-s24fe"
            ),
            SamsungModelCardItem(
                id = "a57",
                name = "Galaxy A57 5G",
                imageRes = R.drawable.phone_samsung_a57_5g,
                listingId = "demo-samsung-a57-5g"
            ),
            SamsungModelCardItem(
                id = "a37",
                name = "Galaxy A37 5G",
                imageRes = R.drawable.phone_samsung_a37_5g,
                listingId = "demo-samsung-a37-5g"
            ),
            SamsungModelCardItem(
                id = "a27",
                name = "Galaxy A27 5G",
                imageRes = R.drawable.phone_samsung_a27_5g,
                listingId = "demo-samsung-a27-5g"
            ),
            SamsungModelCardItem(
                id = "f70p",
                name = "Galaxy F70 Pro 5G",
                imageRes = R.drawable.phone_samsung_f70_pro_5g,
                listingId = "demo-samsung-f70-pro-5g"
            ),
            SamsungModelCardItem(
                id = "m47",
                name = "Galaxy M47 5G",
                imageRes = R.drawable.phone_samsung_m47_5g,
                listingId = "demo-samsung-m47-5g"
            )
        )
    }

    val filteredModels = remember(searchQuery) {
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
                    .height(118.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                val imageSource: Any = if (model.imageRes != 0 && model.imageRes != R.drawable.phone_samsung) {
                    model.imageRes
                } else {
                    DemoCatalog.getServerImageUrl("samsung", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageSource)
                        .crossfade(true)
                        .placeholder(model.imageRes)
                        .error(model.imageRes)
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
        }
    }
}
