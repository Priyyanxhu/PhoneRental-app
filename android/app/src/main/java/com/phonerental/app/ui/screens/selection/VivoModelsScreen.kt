package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Tune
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
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.local.DynamicBrandPhoneItem
import com.phonerental.app.ui.theme.PhoneRentalTheme

typealias VivoModelCardItem = DynamicBrandPhoneItem

private val VivoEmeraldPrimary = Color(0xFF006948)
private val VivoEmeraldLight = Color(0x1A006948) // primary/10

@Composable
fun VivoModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    LaunchedEffect(Unit) {
        DemoCatalog.loadCatalogInBackground(force = true)
    }

    var searchQuery by remember { mutableStateOf("") }

    val catalogVersion = DemoCatalog.catalogVersion
    val fallbackVivoModels = remember {
        listOf(
            VivoModelCardItem(
                id = "vt5",
                brand = "Vivo",
                name = "Vivo T5",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBqODAytSITiH0HVF37UKKMrBgc0mPp2wUH6qyE4a3pfuJQRrxAVgu7pF0hWLhTpgN7L_UMqdZWQaWeuHo1Fo7u5O7tpDx3dCWc0rlwrUduBR2MdZi5ZbsIqkdh3Ntpj1TufbESUsIVBSNwKWZlNr1KzFbKVh_ur1-Zr9K-Qgnk4JbU94OhRdnerHg0ybigJXIBeVrF1kxMYrnYtCktKLHP9Tm7dkt-76hfkmryxQu_",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-t5"
            ),
            VivoModelCardItem(
                id = "vs2fe",
                brand = "Vivo",
                name = "Vivo S2 FE",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrASJX7nrc0Grcva9WywNlydrFZ4vVR5raT1towQDGwoE1PtBIozjDbvflXHnADuOZToO6nXCpzh-rMeJUhDDGfiDzKIce1fRPja2FbHweGsKdYs52oblC-G8yEN3QPw_GpzJwz6vhuUuYVcgZH2snRjqVImSU3Oij6TIbap20JmveoI1Ds4XkMZelOvuofnjwN4FQVxzQ_CErCGfSwO0ZQJ2W2OzFKBtH5EDq7opXI",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-s2-fe"
            ),
            VivoModelCardItem(
                id = "vt5p",
                brand = "Vivo",
                name = "Vivo T5 Pro 5G",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDJnC7JKyIWEkzCr9xDUUybaGmHybbmfpD16XLET9tdLY_spBgASyhqed_exKClsH5ntgXiSAFeruzllA6GbYOvSm1QE04Qa9PI-O2KPT0UVXwSLz2loziU66UGrMQe764fA5rcf6jPXlMx4YCfs2wlAaWJZs4KHQutx928Aq4lCwGqNMMDWO25ziWknaSTVuvngmYcZEDOcUt9h-bIEQkfznqQukbBUxBCXSVP4OGS",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-t5-pro-5g"
            ),
            VivoModelCardItem(
                id = "vs2",
                brand = "Vivo",
                name = "Vivo S2",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBHm-eQIZf01Kd0VJWhZT04Y7lG8WYFOt4YXL-G7dad25Qp71eQLBgGfRlbvVAulXWpvNOjA2B5uAR_UqM6ZtnhOajs3T5GBc2CtM90GzRamoAD-LV4W69skLn2Gzv5CWGoqSj9-O_ImfTbFs4ggh3CVQSxS7d85Bn5VEsN6aIz54jmfd_WRnj-SRsZqR3GyDI6Ew2NejcsCbyfw94qlLBw0MSiQbPl9NACtpffPv5p",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-s2"
            ),
            VivoModelCardItem(
                id = "vv70fe",
                brand = "Vivo",
                name = "Vivo V70 FE",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCYvQ5EPelN19I2-9H-Oqs6_rFfKpVTSp9FnItGB2KuF1iRZiuI6_ywuAJuqSHeeI423zUcIUINgGnNQh6jD8UKPsCluf--BmiO2ith0KgoBX37T6wYH7TsJcPwF4kLHtQuoRf40OMjeHorof8UOXAfHCSUo6emDRO08W_vANanAuu5U7nAL_9A4zpQdbkG1Ac6AAIv8vJJBslhfmRi5QsFTcGjQDBQOHthVpXhqGF-",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-v70-fe"
            ),
            VivoModelCardItem(
                id = "v40p",
                brand = "Vivo",
                name = "Vivo V40 Pro",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrAt3_qfLWBn1fj_tLzjrq8Xslbu4MJGoQh1LLhVTvFNvO_UOPbeItoHjBzFzRqvlz0aMv6qNqVcjiDDP8d4P_T8o0L945_U2Pl3UdT_77SZNEr7GsKxc8djIpa5RMu8kMBIaA3kyQxV-t1VQ8XeoFht4biXSKQ7WzIv87s6LH39I0FIxPXhmtNd0qG4SKSEDXXaZGJ-8lI9K8LZbysh0F-y29lRyW2ZRh9Qfwu48P0M",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-2026-v40p"
            ),
            VivoModelCardItem(
                id = "vv70",
                brand = "Vivo",
                name = "Vivo V70",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBqODAytSITiH0HVF37UKKMrBgc0mPp2wUH6qyE4a3pfuJQRrxAVgu7pF0hWLhTpgN7L_UMqdZWQaWeuHo1Fo7u5O7tpDx3dCWc0rlwrUduBR2MdZi5ZbsIqkdh3Ntpj1TufbESUsIVBSNwKWZlNr1KzFbKVh_ur1-Zr9K-Qgnk4JbU94OhRdnerHg0ybigJXIBeVrF1kxMYrnYtCktKLHP9Tm7dkt-76hfkmryxQu_",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-v70"
            ),
            VivoModelCardItem(
                id = "vv80",
                brand = "Vivo",
                name = "Vivo V80",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrASJX7nrc0Grcva9WywNlydrFZ4vVR5raT1towQDGwoE1PtBIozjDbvflXHnADuOZToO6nXCpzh-rMeJUhDDGfiDzKIce1fRPja2FbHweGsKdYs52oblC-G8yEN3QPw_GpzJwz6vhuUuYVcgZH2snRjqVImSU3Oij6TIbap20JmveoI1Ds4XkMZelOvuofnjwN4FQVxzQ_CErCGfSwO0ZQJ2W2OzFKBtH5EDq7opXI",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-v80"
            ),
            VivoModelCardItem(
                id = "vv70e",
                brand = "Vivo",
                name = "Vivo V70 Elite",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDJnC7JKyIWEkzCr9xDUUybaGmHybbmfpD16XLET9tdLY_spBgASyhqed_exKClsH5ntgXiSAFeruzllA6GbYOvSm1QE04Qa9PI-O2KPT0UVXwSLz2loziU66UGrMQe764fA5rcf6jPXlMx4YCfs2wlAaWJZs4KHQutx928Aq4lCwGqNMMDWO25ziWknaSTVuvngmYcZEDOcUt9h-bIEQkfznqQukbBUxBCXSVP4OGS",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-v70-elite"
            ),
            VivoModelCardItem(
                id = "vx200",
                brand = "Vivo",
                name = "Vivo X200",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBHm-eQIZf01Kd0VJWhZT04Y7lG8WYFOt4YXL-G7dad25Qp71eQLBgGfRlbvVAulXWpvNOjA2B5uAR_UqM6ZtnhOajs3T5GBc2CtM90GzRamoAD-LV4W69skLn2Gzv5CWGoqSj9-O_ImfTbFs4ggh3CVQSxS7d85Bn5VEsN6aIz54jmfd_WRnj-SRsZqR3GyDI6Ew2NejcsCbyfw94qlLBw0MSiQbPl9NACtpffPv5p",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-2026-vx200"
            ),
            VivoModelCardItem(
                id = "vx300fe",
                brand = "Vivo",
                name = "Vivo X300 FE",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCYvQ5EPelN19I2-9H-Oqs6_rFfKpVTSp9FnItGB2KuF1iRZiuI6_ywuAJuqSHeeI423zUcIUINgGnNQh6jD8UKPsCluf--BmiO2ith0KgoBX37T6wYH7TsJcPwF4kLHtQuoRf40OMjeHorof8UOXAfHCSUo6emDRO08W_vANanAuu5U7nAL_9A4zpQdbkG1Ac6AAIv8vJJBslhfmRi5QsFTcGjQDBQOHthVpXhqGF-",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-x300-fe"
            ),
            VivoModelCardItem(
                id = "vx200t",
                brand = "Vivo",
                name = "Vivo X200T",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrAt3_qfLWBn1fj_tLzjrq8Xslbu4MJGoQh1LLhVTvFNvO_UOPbeItoHjBzFzRqvlz0aMv6qNqVcjiDDP8d4P_T8o0L945_U2Pl3UdT_77SZNEr7GsKxc8djIpa5RMu8kMBIaA3kyQxV-t1VQ8XeoFht4biXSKQ7WzIv87s6LH39I0FIxPXhmtNd0qG4SKSEDXXaZGJ-8lI9K8LZbysh0F-y29lRyW2ZRh9Qfwu48P0M",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-x200t"
            ),
            VivoModelCardItem(
                id = "vx200p",
                brand = "Vivo",
                name = "Vivo X200 Pro",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBqODAytSITiH0HVF37UKKMrBgc0mPp2wUH6qyE4a3pfuJQRrxAVgu7pF0hWLhTpgN7L_UMqdZWQaWeuHo1Fo7u5O7tpDx3dCWc0rlwrUduBR2MdZi5ZbsIqkdh3Ntpj1TufbESUsIVBSNwKWZlNr1KzFbKVh_ur1-Zr9K-Qgnk4JbU94OhRdnerHg0ybigJXIBeVrF1kxMYrnYtCktKLHP9Tm7dkt-76hfkmryxQu_",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-2026-vx200p"
            ),
            VivoModelCardItem(
                id = "vx300u",
                brand = "Vivo",
                name = "Vivo X300 Ultra",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrASJX7nrc0Grcva9WywNlydrFZ4vVR5raT1towQDGwoE1PtBIozjDbvflXHnADuOZToO6nXCpzh-rMeJUhDDGfiDzKIce1fRPja2FbHweGsKdYs52oblC-G8yEN3QPw_GpzJwz6vhuUuYVcgZH2snRjqVImSU3Oij6TIbap20JmveoI1Ds4XkMZelOvuofnjwN4FQVxzQ_CErCGfSwO0ZQJ2W2OzFKBtH5EDq7opXI",
                imageRes = R.drawable.phone_vivo,
                listingId = "demo-vivo-x300-ultra"
            )
        )
    }

    val vivoModels = remember(catalogVersion) {
        DemoCatalog.getBrandModels("Vivo", fallbackVivoModels)
    }

    val filteredModels = remember(searchQuery, vivoModels) {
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
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top Bar: Back button, Title "Vivo Smartphones", Top-right emerald phone icon badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onBack() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Go back",
                                    tint = Color(0xFF334155),
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Text(
                                text = "Vivo Smartphones",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                letterSpacing = (-0.3).sp
                            )
                        }

                        // Emerald rounded icon badge (smartphone)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(VivoEmeraldLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = "Smartphone",
                                tint = VivoEmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Search Bar: rounded-full, border-gray-200, focus primary
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = CircleShape,
                        color = Color.White,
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
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )

                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.weight(1f),
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF1E293B)
                                ),
                                singleLine = true,
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search 14 Vivo models (e.g. X200, V40)...",
                                            fontSize = 13.5.sp,
                                            color = Color(0xFF94A3B8),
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
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(16.dp)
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
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                shadowElevation = 4.dp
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
                    // Explore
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
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Explore",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    // Devices (Active Emerald Green)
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
                            tint = VivoEmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Devices",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = VivoEmeraldPrimary
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(VivoEmeraldPrimary)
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
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Profile",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        },
        containerColor = Color.White
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (filteredModels.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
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
                                text = "Try searching for X200, V40, or T5",
                                fontSize = 13.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // 2-Column Catalog Grid matching grid grid-cols-2 gap-3.5
                items(filteredModels.chunked(2)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (i in 0 until 2) {
                            if (i < rowItems.size) {
                                VivoModelCard(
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
        shape = RoundedCornerShape(16.dp), // rounded-2xl
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)), // border-gray-100
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp), // p-3.5
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // w-full h-44 flex items-center justify-center mb-3 overflow-hidden
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val context = LocalContext.current
                val _version = DemoCatalog.catalogVersion
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("Vivo", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("vivo", model.name)
                    ?: model.imageUrl.takeIf { it.isNotBlank() && !it.contains("unsplash") }
                val localRes = DemoCatalog.getLocalDrawableForModel(context, "vivo", model.name)
                val imageSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    com.phonerental.app.util.ImageUrlResolver.resolve(dynamicUrl)
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else {
                    DemoCatalog.getServerImageUrl("vivo", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageSource)
                        .crossfade(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_vivo)
                        .error(if (localRes != 0) localRes else R.drawable.phone_vivo)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            // font-headline-sm text-sm font-semibold text-slate-800 tracking-tight w-full truncate
            val displayTitle = if (model.name.startsWith("Vivo", ignoreCase = true)) model.name else "Vivo ${model.name}"
            Text(
                text = displayTitle,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Dynamic Live Price Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₹${model.monthlyRent.toInt()}/mo",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = VivoEmeraldPrimary
                )
                Text(
                    text = "Dep ₹${model.deposit.toInt()}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // RAM & Storage Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val ram = model.ramOptions.firstOrNull() ?: "8 GB"
                val storage = model.storageOptions.firstOrNull() ?: "128 GB"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = ram,
                        fontSize = 9.5.sp,
                        color = Color(0xFF475569),
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = storage,
                        fontSize = 9.5.sp,
                        color = Color(0xFF475569),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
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
