package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.theme.*

data class OppoModelCardItem(
    val id: String,
    val name: String,
    val imageUrl: String,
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

    // Exactly 5 Oppo models matching the Stitch design
    val oppoModels = remember {
        listOf(
            OppoModelCardItem(
                id = "fx8pro",
                name = "Oppo Find X8 Pro",
                imageUrl = "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=600&auto=format&fit=crop",
                listingId = "demo-2026-fx8pro"
            ),
            OppoModelCardItem(
                id = "fx8",
                name = "Oppo Find X8",
                imageUrl = "https://images.unsplash.com/photo-1565849904461-04a58ad377e0?w=600&auto=format&fit=crop",
                listingId = "demo-2026-fx8"
            ),
            OppoModelCardItem(
                id = "rn13p",
                name = "Oppo Reno 13 Pro",
                imageUrl = "https://images.unsplash.com/photo-1580910051074-3eb694886505?w=600&auto=format&fit=crop",
                listingId = "demo-oppo-reno13p"
            ),
            OppoModelCardItem(
                id = "rn12p",
                name = "Oppo Reno 12 Pro",
                imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600&auto=format&fit=crop",
                listingId = "demo-oppo-reno12p"
            ),
            OppoModelCardItem(
                id = "fn3flip",
                name = "Oppo Find N3 Flip",
                imageUrl = "https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=600&auto=format&fit=crop",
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
                    // Left: Back button + OPPO Green Badge + Title & Subtitle
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // OPPO Green Badge
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF008940)),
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

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "OPPO",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Hasselblad & AI Imaging",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    // Right: Notification Bell + Dark Green User Avatar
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

                        Spacer(modifier = Modifier.width(4.dp))

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF047857))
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
        containerColor = LightBg
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            IconButton(
                                onClick = { },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "Filter",
                                    tint = Color(0xFF059669),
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
                        focusedBorderColor = Color(0xFFCBD5E1),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    )
                )
            }

            // 2. 2-Column Grid of 5 Oppo Models
            items(filteredModels.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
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
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Soft Light Container with real Oppo Device Image & fallback
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val fallbackRes = if (model.name.contains("Flip", ignoreCase = true)) {
                    R.drawable.phone_flip
                } else {
                    R.drawable.phone_oppo
                }
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(model.imageUrl.ifBlank { fallbackRes })
                        .crossfade(true)
                        .placeholder(fallbackRes)
                        .error(fallbackRes)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = model.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

