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
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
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
fun LaptopCatalogScreen(
    onBack: () -> Unit,
    onLaptopClick: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCompany by remember { mutableStateOf("All Laptops") }

    val companies = listOf("All Laptops", "Apple", "Dell", "Lenovo", "HP", "ASUS")

    val allLaptops = remember { DemoCatalog.laptopDevices }

    val filteredLaptops = remember(searchQuery, selectedCompany) {
        allLaptops.filter { laptop ->
            val matchesCompany = when (selectedCompany) {
                "All Laptops" -> true
                else -> laptop.brand.equals(selectedCompany, ignoreCase = true)
            }
            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim().lowercase()
                laptop.title.lowercase().contains(q) ||
                        laptop.brand.lowercase().contains(q) ||
                        laptop.model.lowercase().contains(q) ||
                        laptop.processor.lowercase().contains(q) ||
                        laptop.condition.lowercase().contains(q)
            }
            matchesCompany && matchesQuery
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Laptop Rentals",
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
                                "Search MacBook, XPS, ThinkPad, ROG...",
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
                    val count = if (company == "All Laptops") {
                        allLaptops.size
                    } else {
                        allLaptops.count { it.brand.equals(company, ignoreCase = true) }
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
                    text = "${filteredLaptops.size} high-performance laptops available",
                    fontSize = 13.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Zero deposit on KYC",
                    fontSize = 12.sp,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Laptop Listings
            if (filteredLaptops.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.LaptopMac,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No laptops found",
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
                    items(filteredLaptops, key = { it.id }) { laptop ->
                        LaptopCatalogCard(
                            laptop = laptop,
                            onRentClick = { onLaptopClick(laptop.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaptopCatalogCard(
    laptop: DemoDevice,
    onRentClick: () -> Unit
) {
    val specs = remember(laptop.brand, laptop.model, DemoCatalog.catalogVersion) {
        DemoCatalog.getPhoneSpecsForModel(laptop.brand, laptop.model)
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
                // Laptop Image
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LightBg),
                    contentAlignment = Alignment.Center
                ) {
                    val laptopContext = LocalContext.current
                    val laptopImageUrl = remember(laptop.imageUrl) {
                        com.phonerental.app.util.ImageUrlResolver.toCardUrl(laptop.imageUrl)
                    }
                    val laptopRequest = remember(laptopImageUrl) {
                        ImageRequest.Builder(laptopContext)
                            .data(laptopImageUrl)
                            .size(320)
                            .crossfade(100)
                            .allowHardware(true)
                            .allowRgb565(true)
                            .placeholder(R.drawable.category_laptop)
                            .error(R.drawable.category_laptop)
                            .build()
                    }
                    AsyncImage(
                        model = laptopRequest,
                        contentDescription = laptop.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                // Laptop Core Details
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
                            text = laptop.brand.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftBlueText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Title
                    Text(
                        text = laptop.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Display / Condition info
                    Text(
                        text = laptop.condition,
                        fontSize = 12.sp,
                        color = TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )

                    // Processor chip
                    if (laptop.processor.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Speed,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = laptop.processor,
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
                        text = "SSD: ${specs.storageOptions.take(3).joinToString("/")}",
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
                            text = "₹${laptop.rent.toInt()}",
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
                        text = "₹${laptop.deposit.toInt()} refundable deposit",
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
                        text = "Rent Laptop",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
