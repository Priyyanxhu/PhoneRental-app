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
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Smartphone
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
import com.phonerental.app.ui.theme.PhoneRentalTheme
import com.phonerental.app.util.ImageUrlResolver

data class GoogleModelCardItem(
    val id: String,
    val name: String,
    val category: String = "pixel9",
    val imageFileName: String = "phone_pixel.png",
    val imageRes: Int = R.drawable.phone_pixel,
    val listingId: String
)

private val GoogleEmeraldPrimary = Color(0xFF006948)
private val GoogleSurfaceLowest = Color(0xFFFFFFFF)
private val GoogleSurfaceContainer = Color(0xFFE5EEFF)
private val GoogleOnSurface = Color(0xFF0B1C30)
private val GoogleOnSurfaceVariant = Color(0xFF3D4A42)
private val GoogleSecondary = Color(0xFF565E74)

@Composable
fun GoogleModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") }

    val googleModels = remember {
        listOf(
            GoogleModelCardItem(
                id = "px9",
                name = "Pixel 9",
                category = "pixel9",
                imageFileName = "phone_pixel_9.png",
                listingId = "demo-2026-px9"
            ),
            GoogleModelCardItem(
                id = "px9p",
                name = "Pixel 9 Pro",
                category = "pixel9",
                imageFileName = "phone_pixel_9pro.png",
                listingId = "demo-2026-px9p"
            ),
            GoogleModelCardItem(
                id = "px9pxl",
                name = "Pixel 9 Pro XL",
                category = "pixel9",
                imageFileName = "phone_pixel_9pro_xl.png",
                listingId = "demo-2026-px9pxl"
            ),
            GoogleModelCardItem(
                id = "px9fold",
                name = "Pixel 9 Pro Fold",
                category = "pixel9 foldable",
                imageFileName = "phone_pixel_9pro_fold.png",
                listingId = "demo-2026-px9fold"
            ),
            GoogleModelCardItem(
                id = "px10a",
                name = "Pixel 10a",
                category = "pixel10",
                imageFileName = "phone_google_pixel_10a.png",
                listingId = "demo-google-pixel-10a"
            ),
            GoogleModelCardItem(
                id = "px11",
                name = "Google Pixel 11",
                category = "pixel11",
                imageFileName = "phone_google_pixel_11.png",
                listingId = "demo-google-pixel-11"
            ),
            GoogleModelCardItem(
                id = "px11p",
                name = "Google Pixel 11 Pro",
                category = "pixel11",
                imageFileName = "phone_google_pixel_11_pro.png",
                listingId = "demo-google-pixel-11-pro"
            ),
            GoogleModelCardItem(
                id = "px11pxl",
                name = "Google Pixel 11 Pro XL",
                category = "pixel11",
                imageFileName = "phone_google_pixel_11_pro_xl.png",
                listingId = "demo-google-pixel-11-pro-xl"
            ),
            GoogleModelCardItem(
                id = "px11fold",
                name = "Google Pixel 11 Pro Fold",
                category = "pixel11 foldable",
                imageFileName = "phone_google_pixel_11_pro_fold.png",
                listingId = "demo-google-pixel-11-pro-fold"
            )
        )
    }

    val filteredModels = remember(searchQuery, selectedFilter) {
        googleModels.filter { model ->
            val matchesSearch = searchQuery.isBlank() || model.name.contains(searchQuery.trim(), ignoreCase = true)
            val matchesCategory = selectedFilter == "all" || model.category.contains(selectedFilter)
            matchesSearch && matchesCategory
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = GoogleSurfaceLowest,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Bar: Back button | "Explore" Title | Notifications & User Avatar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Go back",
                                tint = GoogleOnSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Text(
                            text = "Explore",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GoogleOnSurface,
                            letterSpacing = (-0.18).sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onNotifications() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = GoogleOnSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                // Active indicator dot
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-8).dp, y = 8.dp)
                                        .clip(CircleShape)
                                        .background(GoogleEmeraldPrimary)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(GoogleEmeraldPrimary)
                                    .clickable { onProfile() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Person,
                                    contentDescription = "Profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Search Bar with 16dp rounded corners (rounded-2xl)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = GoogleSurfaceLowest,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 0.5.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = GoogleSecondary,
                                modifier = Modifier.size(20.dp)
                            )

                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.weight(1f),
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = GoogleOnSurface
                                ),
                                singleLine = true,
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search Pixel models...",
                                            fontSize = 14.sp,
                                            color = GoogleSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = GoogleSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Mic,
                                    contentDescription = "Voice search",
                                    tint = GoogleSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    // Category Filter Horizontal Scroll
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        val filterPills = listOf(
                            "all" to "All (9)",
                            "pixel9" to "Pixel 9 Series",
                            "pixel10" to "Pixel 10 Series",
                            "pixel11" to "Pixel 11 Series",
                            "foldable" to "Foldables"
                        )
                        items(filterPills) { (filterKey, filterLabel) ->
                            val isSelected = selectedFilter == filterKey
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) GoogleEmeraldPrimary else GoogleSurfaceContainer,
                                shadowElevation = if (isSelected) 1.dp else 0.dp,
                                modifier = Modifier
                                    .height(32.dp)
                                    .clickable { selectedFilter = filterKey }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = filterLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else GoogleOnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = Color.White.copy(alpha = 0.95f),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                shadowElevation = 8.dp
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
                    // Explore (Active Tab)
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
                            tint = GoogleEmeraldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Explore",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoogleEmeraldPrimary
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
                            tint = GoogleOnSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Devices",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = GoogleOnSurfaceVariant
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
                            tint = GoogleOnSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Profile",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = GoogleOnSurfaceVariant
                        )
                    }
                }
            }
        },
        containerColor = GoogleSurfaceLowest
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (filteredModels.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(GoogleSurfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.SearchOff,
                                contentDescription = null,
                                tint = GoogleSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "No Pixel models found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GoogleOnSurface
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Try searching by series like \"Pixel 9\", \"Pro\", or \"Fold\".",
                            fontSize = 12.sp,
                            color = GoogleSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 240.dp)
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                searchQuery = ""
                                selectedFilter = "all"
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoogleEmeraldPrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Reset Filters",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                // 2-Column Catalog Grid (grid grid-cols-2 gap-3.5)
                items(filteredModels.chunked(2)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (i in 0 until 2) {
                            if (i < rowItems.size) {
                                GooglePhoneCard(
                                    item = rowItems[i],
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
private fun GooglePhoneCard(
    item: GoogleModelCardItem,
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
            // Product Image Container: h-40 (160dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(ImageUrlResolver.resolve("/images/phones/${item.imageFileName}"))
                        .crossfade(true)
                        .placeholder(R.drawable.phone_pixel)
                        .error(R.drawable.phone_pixel)
                        .build(),
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Model Title: font-headline-sm text-headline-sm text-on-surface mt-2 tracking-tight
            Text(
                text = item.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = GoogleOnSurface,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
                letterSpacing = (-0.18).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewGoogleModelsScreen() {
    PhoneRentalTheme {
        GoogleModelsScreen(
            onBack = {},
            onModelClick = {},
            onNotifications = {},
            onProfile = {},
            onNavigate = {}
        )
    }
}
