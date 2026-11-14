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

data class OppoModelCardItem(
    val id: String,
    val name: String,
    val imageRes: Int = R.drawable.phone_placeholder,
    val listingId: String
)

@Composable
fun OppoModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }

    // Oppo models catalog
    val oppoModels = remember {
        listOf(
            OppoModelCardItem(
                id = "rn15p",
                name = "Reno15 Pro 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno15-pro-5g"
            ),
            OppoModelCardItem(
                id = "rn15pm",
                name = "Reno15 Pro Mini 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno15-pro-mini-5g"
            ),
            OppoModelCardItem(
                id = "rn15",
                name = "Reno15 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno15-5g"
            ),
            OppoModelCardItem(
                id = "rn15c",
                name = "Reno15c 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno15c-5g"
            ),
            OppoModelCardItem(
                id = "fx9s",
                name = "Find X9s",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-find-x9s"
            ),
            OppoModelCardItem(
                id = "fx9u",
                name = "Find X9 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-find-x9-ultra"
            ),
            OppoModelCardItem(
                id = "rn16",
                name = "Reno16 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno16-5g"
            ),
            OppoModelCardItem(
                id = "rn16c",
                name = "Reno16c 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno16c-5g"
            ),
            OppoModelCardItem(
                id = "f33p",
                name = "F33 Pro 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-f33-pro-5g"
            ),
            OppoModelCardItem(
                id = "f33",
                name = "F33 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-f33-5g"
            ),
            OppoModelCardItem(
                id = "a6p",
                name = "A6 Pro 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-a6-pro-5g"
            ),
            OppoModelCardItem(
                id = "fx8pro",
                name = "Oppo Find X8 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-fx8pro"
            ),
            OppoModelCardItem(
                id = "fx8",
                name = "Oppo Find X8",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-fx8"
            ),
            OppoModelCardItem(
                id = "rn13p",
                name = "Oppo Reno 13 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno13p"
            ),
            OppoModelCardItem(
                id = "rn12p",
                name = "Oppo Reno 12 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-reno12p"
            ),
            OppoModelCardItem(
                id = "fn3flip",
                name = "Oppo Find N3 Flip",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-oppo-findn3flip"
            )
        )
    }

    val filteredModels = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            oppoModels
        } else {
            val q = searchQuery.trim().lowercase()
            oppoModels.filter { it.name.lowercase().contains(q) }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color(0xFFF9F8FE), // Matching Stitch subtle light lavender background
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Back button + OPPO Green Badge + Title & Subtitle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // OPPO Forest Green Badge
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF006837)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "OPPO",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Column {
                            Text(
                                text = "OPPO",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Hasselblad & AI Imaging",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    // Right: Notification Bell + Solid Forest Green User Avatar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onNotifications,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF006837))
                                .clickable { onProfile() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = "Profile",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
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
        containerColor = Color(0xFFF9F8FE) // Matching Stitch soft background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Structured Search & Filter Bar (Matching Stitch UI)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search Oppo Find, Reno, specs...",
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
                            tint = Color(0xFF64748B),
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
                            IconButton(
                                onClick = { },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "Filter",
                                    tint = Color(0xFF00783E), // Green filter icon matching Stitch UI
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
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = Color(0xFF00783E),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    )
                )
            }

            // 2. 2-Column Grid of 5 Oppo Models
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
                                text = "No Oppo phones found",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for Find X8, Reno 13, or N3 Flip",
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
                        OppoModelCard(
                            model = pair[0],
                            modifier = Modifier.weight(1f),
                            onClick = { onModelClick(pair[0].listingId) }
                        )
                        if (pair.size > 1) {
                            OppoModelCard(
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
private fun OppoModelCard(
    model: OppoModelCardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Color(0xFFEDEEF6)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Inner Box with real studio phone photo matching Stitch UI
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFFEAEFF7), RoundedCornerShape(14.dp))
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(DemoCatalog.getServerImageUrl("oppo", model.name))
                        .crossfade(true)
                        .placeholder(R.drawable.phone_placeholder)
                        .error(R.drawable.phone_placeholder)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = model.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))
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
