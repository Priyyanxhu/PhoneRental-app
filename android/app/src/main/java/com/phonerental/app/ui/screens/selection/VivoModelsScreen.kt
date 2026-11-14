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

data class VivoModelCardItem(
    val id: String,
    val name: String,
    val imageRes: Int = R.drawable.phone_placeholder,
    val listingId: String
)

@Composable
fun VivoModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }

    // Vivo smartphones matching Apple Models Catalog design
    val vivoModels = remember {
        listOf(
            VivoModelCardItem(
                id = "vx200t",
                name = "Vivo X200T",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-x200t"
            ),
            VivoModelCardItem(
                id = "vx300fe",
                name = "Vivo X300 FE",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-x300-fe"
            ),
            VivoModelCardItem(
                id = "vx300u",
                name = "Vivo X300 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-x300-ultra"
            ),
            VivoModelCardItem(
                id = "vxfold6",
                name = "Vivo X Fold6",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-x-fold6"
            ),
            VivoModelCardItem(
                id = "vv70",
                name = "Vivo V70",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-v70"
            ),
            VivoModelCardItem(
                id = "vv70e",
                name = "Vivo V70 Elite",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-v70-elite"
            ),
            VivoModelCardItem(
                id = "vv70fe",
                name = "Vivo V70 FE",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-v70-fe"
            ),
            VivoModelCardItem(
                id = "vv80",
                name = "Vivo V80",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-v80"
            ),
            VivoModelCardItem(
                id = "vs2",
                name = "Vivo S2",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-s2"
            ),
            VivoModelCardItem(
                id = "vs2fe",
                name = "Vivo S2 FE",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-s2-fe"
            ),
            VivoModelCardItem(
                id = "vt5",
                name = "Vivo T5",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-t5"
            ),
            VivoModelCardItem(
                id = "vt5p",
                name = "Vivo T5 Pro 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-vivo-t5-pro-5g"
            ),
            VivoModelCardItem(
                id = "vx200p",
                name = "Vivo X200 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-vx200p"
            ),
            VivoModelCardItem(
                id = "vx200",
                name = "Vivo X200",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-vx200"
            ),
            VivoModelCardItem(
                id = "v40p",
                name = "Vivo V40 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-v40p"
            ),
            VivoModelCardItem(
                id = "v40",
                name = "Vivo V40",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-v40p"
            ),
            VivoModelCardItem(
                id = "vx100p",
                name = "Vivo X100 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-vx200p"
            ),
            VivoModelCardItem(
                id = "vt3u",
                name = "Vivo T3 Ultra",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-vx200"
            ),
            VivoModelCardItem(
                id = "vv30p",
                name = "Vivo V30 Pro",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-v40p"
            ),
            VivoModelCardItem(
                id = "vy200",
                name = "Vivo Y200 5G",
                imageRes = R.drawable.phone_placeholder,
                listingId = "demo-2026-vx200"
            )
        )
    }

    val filteredModels = remember(searchQuery) {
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
                    // Left: Back button + Vivo Badge & Title "Vivo"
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

                        // Vivo Brand Badge & Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF2563EB)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "vivo",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "Vivo",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = "Zeiss Optics & Portrait",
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
                            text = "Search Vivo X200, V40, Zeiss specs...",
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
                        focusedBorderColor = Color(0xFF2563EB),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    )
                )
            }

            // 2. 2-Column Grid of Vivo Models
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
                                text = "No Vivo models found",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for X200, V40, Pro, or Ultra",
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
                        VivoModelCard(
                            model = pair[0],
                            modifier = Modifier.weight(1f),
                            onClick = { onModelClick(pair[0].listingId) }
                        )
                        if (pair.size > 1) {
                            VivoModelCard(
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
private fun VivoModelCard(
    model: VivoModelCardItem,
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
                        .data(DemoCatalog.getServerImageUrl("vivo", model.name))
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
