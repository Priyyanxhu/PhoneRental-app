package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DemoDevice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SamsungCatalogScreen(
    devices: List<DemoDevice>,
    onDeviceClick: (DemoDevice) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Samsung Catalog", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(padding).background(Color(0xFFF8FAFC))
        ) {
            items(devices) { device ->
                SamsungPhoneCard(device, onClick = { onDeviceClick(device) })
            }
        }
    }
}

@Composable
fun SamsungPhoneCard(device: DemoDevice, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Phone Container with "Screen ON" effect
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val catalogVersion = DemoCatalog.catalogVersion
                val localRes = remember(device.brand, device.model) {
                    DemoCatalog.getLocalDrawableForModel(context, device.brand, device.model)
                }
                val imageSource = remember(device.brand, device.model, device.imageUrl, catalogVersion) {
                    DemoCatalog.resolveCardImageSource(
                        context,
                        device.brand,
                        device.model,
                        device.imageUrl.takeIf { it.isNotBlank() && !it.contains("unsplash") }
                    )
                }
                val imageRequest = remember(imageSource, localRes) {
                    val fallback = if (localRes != 0) localRes else R.drawable.phone_placeholder
                    ImageRequest.Builder(context)
                        .data(imageSource)
                        .size(600)
                        .crossfade(100)
                        .allowHardware(true)
                        .allowRgb565(true)
                        .placeholder(fallback)
                        .error(fallback)
                        .build()
                }

                AsyncImage(
                    model = imageRequest,
                    contentDescription = device.title,
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    contentScale = ContentScale.Fit
                )

                // Subtle "Screen ON" Gradient Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.2f), Color.Transparent)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = device.model,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "Rent: ₹${device.rent.toInt()}/day",
                fontSize = 14.sp,
                color = Color(0xFF64748B)
            )
        }
    }
}
