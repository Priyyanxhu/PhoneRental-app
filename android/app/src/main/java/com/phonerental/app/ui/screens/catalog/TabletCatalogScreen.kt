package com.phonerental.app.ui.screens.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.TabletMac
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DemoDevice
import com.phonerental.app.ui.components.AppTopBar
import com.phonerental.app.ui.theme.*

@Composable
fun TabletCatalogScreen(
    onBack: () -> Unit,
    onTabletClick: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCompany by remember { mutableStateOf("All Tablets") }

    val companies = listOf("All Tablets", "Apple", "Samsung", "Xiaomi", "OnePlus", "Lenovo")

    val allTablets = remember { DemoCatalog.tabletDevices }

    val filteredTablets = remember(searchQuery, selectedCompany) {
        allTablets.filter { tablet ->
            val matchesCompany = when (selectedCompany) {
                "All Tablets" -> true
                else -> tablet.brand.equals(selectedCompany, ignoreCase = true)
            }
            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim().lowercase()
                tablet.title.lowercase().contains(q) ||
                        tablet.brand.lowercase().contains(q) ||
                        tablet.model.lowercase().contains(q) ||
                        tablet.processor.lowercase().contains(q) ||
                        tablet.condition.lowercase().contains(q)
            }
            matchesCompany && matchesQuery
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Tablet Rentals",
                onBack = onBack
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Search Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search iPad, Galaxy Tab, Pad 7...",
                                fontSize = 14.sp,
                                color = TextMuted
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Company Filter Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(companies) { company ->
                    val isSelected = selectedCompany == company
                    val count = if (company == "All Tablets") {
                        allTablets.size
                    } else {
                        allTablets.count { it.brand.equals(company, ignoreCase = true) }
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCompany = company },
                        label = {
                            Text(
                                text = "$company ($count)",
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceWhite,
                            labelColor = TextDark,
                            selectedContainerColor = BrandBlue,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = BorderLight,
                            selectedBorderColor = BrandBlue
                        )
                    )
                }
            }

            // Results summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredTablets.size} tablets available",
                    fontSize = 13.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Free doorstep delivery & return",
                    fontSize = 12.sp,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Tablet Listings
            if (filteredTablets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.TabletMac,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No tablets found",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try adjusting your search or company filter",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredTablets, key = { it.id }) { tablet ->
                        TabletCatalogCard(
                            tablet = tablet,
                            onRentClick = { onTabletClick(tablet.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletCatalogCard(
    tablet: DemoDevice,
    onRentClick: () -> Unit
) {
    val specs = remember(tablet.brand, tablet.model, DemoCatalog.catalogVersion) {
        DemoCatalog.getPhoneSpecsForModel(tablet.brand, tablet.model)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRentClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tablet Image
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LightBg),
                    contentAlignment = Alignment.Center
                ) {
                    val tabletContext = LocalContext.current
                    val tabletImageUrl = remember(tablet.imageUrl) {
                        com.phonerental.app.util.ImageUrlResolver.toCardUrl(tablet.imageUrl)
                    }
                    val tabletRequest = remember(tabletImageUrl) {
                        ImageRequest.Builder(tabletContext)
                            .data(tabletImageUrl)
                            .size(320)
                            .crossfade(100)
                            .allowHardware(true)
                            .allowRgb565(true)
                            .placeholder(R.drawable.category_tablet)
                            .error(R.drawable.category_tablet)
                            .build()
                    }
                    AsyncImage(
                        model = tabletRequest,
                        contentDescription = tablet.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                // Tablet Core Details
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Brand Badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SoftBluePill
                    ) {
                        Text(
                            text = tablet.brand.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftBlueText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Title
                    Text(
                        text = tablet.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Condition / Display info
                    Text(
                        text = tablet.condition,
                        fontSize = 12.sp,
                        color = TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )

                    // Processor chip
                    if (tablet.processor.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tablet.processor,
                                fontSize = 11.sp,
                                color = TextDark,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = BorderLight, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // Specs Configurations Tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // RAM options tag
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = LightBg,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Text(
                        text = "RAM: ${specs.ramOptions.joinToString("/")}",
                        fontSize = 11.sp,
                        color = TextDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Medium
                    )
                }

                // Storage options tag
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = LightBg,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Text(
                        text = "Storage: ${specs.storageOptions.take(3).joinToString("/")}",
                        fontSize = 11.sp,
                        color = TextDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Medium
                    )
                }

                // Colors count tag
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = LightBg,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Text(
                        text = "${specs.colorOptions.size} Colors",
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pricing and Rent Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "₹${tablet.rent.toInt()}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlue
                        )
                        Text(
                            text = " / month",
                            fontSize = 12.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Text(
                        text = "₹${tablet.deposit.toInt()} refundable deposit",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }

                Button(
                    onClick = onRentClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Rent Tablet",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
