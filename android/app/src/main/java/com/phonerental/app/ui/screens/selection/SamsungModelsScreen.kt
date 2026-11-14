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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.R
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*

data class SamsungModelCardItem(
    val id: String,
    val name: String,
    val imageRes: Int = R.drawable.phone_placeholder,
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

    // Samsung Galaxy smartphones matching Apple Models Catalog design
    val samsungModels = remember {
        listOf(
            SamsungModelCardItem(
                id = "s26u",
                name = "Galaxy S26 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-s26-ultra"
            ),
            SamsungModelCardItem(
                id = "s26p",
                name = "Galaxy S26+",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-s26-plus"
            ),
            SamsungModelCardItem(
                id = "s26",
                name = "Galaxy S26",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-s26"
            ),
            SamsungModelCardItem(
                id = "s26fe",
                name = "Galaxy S26 FE",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-s26-fe"
            ),
            SamsungModelCardItem(
                id = "zfold8u",
                name = "Galaxy Z Fold8 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-z-fold8-ultra"
            ),
            SamsungModelCardItem(
                id = "zfold8",
                name = "Galaxy Z Fold8",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-z-fold8"
            ),
            SamsungModelCardItem(
                id = "zflip8",
                name = "Galaxy Z Flip8",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-z-flip8"
            ),
            SamsungModelCardItem(
                id = "a57",
                name = "Galaxy A57 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-a57-5g"
            ),
            SamsungModelCardItem(
                id = "a37",
                name = "Galaxy A37 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-a37-5g"
            ),
            SamsungModelCardItem(
                id = "a27",
                name = "Galaxy A27 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-a27-5g"
            ),
            SamsungModelCardItem(
                id = "m47",
                name = "Galaxy M47 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-m47-5g"
            ),
            SamsungModelCardItem(
                id = "f70p",
                name = "Galaxy F70 Pro 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-samsung-f70-pro-5g"
            ),
            SamsungModelCardItem(
                id = "s25u",
                name = "Galaxy S25 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-s25u"
            ),
            SamsungModelCardItem(
                id = "s25p",
                name = "Galaxy S25+",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-s25p"
            ),
            SamsungModelCardItem(
                id = "s25",
                name = "Galaxy S25",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-s25"
            ),
            SamsungModelCardItem(
                id = "zfold6",
                name = "Galaxy Z Fold 6",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-zfold6"
            ),
            SamsungModelCardItem(
                id = "zflip6",
                name = "Galaxy Z Flip 6",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-zflip6"
            ),
            SamsungModelCardItem(
                id = "s24fe",
                name = "Galaxy S24 FE",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-s24fe"
            ),
            SamsungModelCardItem(
                id = "s24u",
                name = "Galaxy S24 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-s25u"
            ),
            SamsungModelCardItem(
                id = "a55",
                name = "Galaxy A55 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-s25"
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
                color = Color(0xFFF8FAFC), // bg-slate-50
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
                    // Left: Back button + Samsung Badge & Title "Samsung Galaxy"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Back Navigation Button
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

                        // Samsung Brand Badge & Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1428A0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SAM",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "Samsung Galaxy",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = "Galaxy AI & Flagships",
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
                        // Notifications Button with Emerald Indicator Dot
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
                            // Notification indicator dot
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

                        // User Profile Button ("JD")
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(12.dp))
                                .background(Color(0xFFD1FAE5))
                                .clickable { onProfile() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "JD",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46)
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
        containerColor = Color(0xFFF8FAFC) // bg-slate-50
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Structured Search & Filter Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search Galaxy model, S25, Fold, Flip...",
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
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            if (searchQuery.isNotEmpty()) {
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
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .height(18.dp)
                                    .width(1.dp)
                                    .background(Color(0xFFE2E8F0))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "Filter",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    singleLine = true,
                    maxLines = 1,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = Color(0xFF1428A0),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    )
                )
            }

            // 2. 2-Column Grid of Samsung Models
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
                                text = "No Samsung Galaxy models found",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for S25, Ultra, Fold, or Flip",
                                fontSize = 13.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredModels.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SamsungModelCard(
                            model = pair[0],
                            modifier = Modifier.weight(1f),
                            onClick = { onModelClick(pair[0].listingId) }
                        )
                        if (pair.size > 1) {
                            SamsungModelCard(
                                model = pair[1],
                                modifier = Modifier.weight(1f),
                                onClick = { onModelClick(pair[1].listingId) }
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
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Square/Rounded-xl image box matching Apple Catalog style
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(DemoCatalog.getServerImageUrl("samsung", model.name))
                        .crossfade(true)
                        .placeholder(R.drawable.phone_placeholder)
                        .error(R.drawable.phone_placeholder)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Text title matching Apple Catalog styling
            Text(
                text = model.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewSamsungModelsScreen() {
    PhoneRentalTheme {
        SamsungModelsScreen(
            onBack = {},
            onModelClick = {},
            onNotifications = {},
            onProfile = {},
            onNavigate = {}
        )
    }
}
