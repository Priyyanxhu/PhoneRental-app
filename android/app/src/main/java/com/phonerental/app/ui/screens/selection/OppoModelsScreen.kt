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
import com.phonerental.app.ui.theme.PhoneRentalTheme

data class OppoModelCardItem(
    val id: String,
    val name: String,
    val series: String = "all",
    val imageUrl: String = "",
    val imageRes: Int = R.drawable.phone_oppo,
    val listingId: String,
    val monthlyRent: Double = 0.0,
    val dailyRent: Double = 0.0,
    val deposit: Double = 0.0,
    val ramOptions: List<String> = emptyList(),
    val storageOptions: List<String> = emptyList(),
    val colorOptions: List<String> = emptyList()
)

private val OppoGreenPrimary = Color(0xFF006948)
private val OppoSurfaceBackground = Color(0xFFFFFFFF)
private val OppoSurfaceLow = Color(0xFFEFF4FF)
private val OppoTextDark = Color(0xFF0B1C30)
private val OppoTextMuted = Color(0xFF64748B)

@Composable
fun OppoModelsScreen(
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
    var selectedSeries by remember { mutableStateOf("all") }

    // Exactly all 15 Oppo models matching the fallback specification
    val fallbackOppoModels = remember {
        listOf(
            OppoModelCardItem(
                id = "a6p",
                name = "A6 Pro 5G",
                series = "a",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCm9GJ6jtYD5uLsyh-KMdngv96XomWuvYSWtuevfMgDK_itfKPa8MqEbH4pM3EUZze8k3hwQKFrF2ba5SF5vYbZ5Umfu-vJbaSghz9ENaqo0j-s2cCu37rmML4UhlXf_2apRCPfFJaehDzt6_oz9rox34nQTXOkjdG8osl0twlRjBkkvLoY1Jf6-v5nxDu6nnbnivtdBTfwovpHqJx4BV_1pgbLNEl7iIARdQC9yCs",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-a6-pro-5g"
            ),
            OppoModelCardItem(
                id = "f33",
                name = "F33 5G",
                series = "f",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDkzPS2pibzUHelWmA9PbWLrmzrmRV8w9VJjXkOOq5mh7-OGMQBK35fhDFwAL6EucC7zsjG16RJ7y4qeU5Z4alvakdC2M9klZGgX4s5CnvmG1bbqkVvmodeLyGoMXl2ip9yubaBj5NiExZgbP8OVpbE4wdvYgZgmB7XHKdYLrzdg-sY7HizWLxuxuyMOWH7Y1evUFpoZChtyyzD-FH1WnLaxUMcNANGXqsLftji-nCJ",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-f33-5g"
            ),
            OppoModelCardItem(
                id = "f33p",
                name = "F33 Pro 5G",
                series = "f",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCuEyvrFkkjURIMGF1Cg5KyEJlweGhBIzMVw7Z0B4BFxQrGyDYUaD-FocBBiE2yFKk89mCx1yDOEo7JAQthLO26HpZxrY8BlyjGnkKbeO0Iik4xg7oHrRVvo-LgD_Aque6MKHKcuxHnmk9aAJEeS4XQHtMSYQUNSxPpCFKW7PbWOBpcTuz7fxxr3MCqUqjhWlq-jbZwpEJQRzFONvAYrS0wulwhziVey2IEg59_Bz-V",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-f33-pro-5g"
            ),
            OppoModelCardItem(
                id = "fx9s",
                name = "Find X9s",
                series = "find",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBQWSGWOcOy1eV5SvLoxiMnoSCCFdbdJ5pwZFN3lD36qEqKwxvokbO9iycxoLi8SLv6sIjDI0kPyZ9SSg5nnbrIkENBkx7xfSL0A01yOhdIL17QxvGQWpI7knxfG4-D2a9aGOIoTuJfL1xmKWEYkFuerFchDMDSQDLXu5Yv9CVFcq9Dogmu3w1AZbUwKz1TbVI5ikL4G8L4JWY8PWzFU0q8t-jXmWi9DdCCtEElcMH-",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-find-x9s"
            ),
            OppoModelCardItem(
                id = "fx9u",
                name = "Find X9 Ultra",
                series = "find",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrA3lZ--Ki8ayRQMXrLvEe_V3SR3nHQY0uNkwxOGLt7PJj9Peol85QzI3J6HrENJWH9lYxj9fRiHyLV-mit6xksKRPHfJdZsWjXmMoPfk4huuAp35YX0PIpX9TWtjn6xqP7wdL-htB8nUHmVs999zctfJW4-ICHLqf1Z5krJlmWTNWUlcgp8QHmyWOdbVKOKxoUBkf9j-QoUbcJo9DGUVLTID2OcTti5n26FylnIbg",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-find-x9-ultra"
            ),
            OppoModelCardItem(
                id = "rn12p",
                name = "Reno 12 Pro",
                series = "reno",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDkzPS2pibzUHelWmA9PbWLrmzrmRV8w9VJjXkOOq5mh7-OGMQBK35fhDFwAL6EucC7zsjG16RJ7y4qeU5Z4alvakdC2M9klZGgX4s5CnvmG1bbqkVvmodeLyGoMXl2ip9yubaBj5NiExZgbP8OVpbE4wdvYgZgmB7XHKdYLrzdg-sY7HizWLxuxuyMOWH7Y1evUFpoZChtyyzD-FH1WnLaxUMcNANGXqsLftji-nCJ",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-reno12p"
            ),
            OppoModelCardItem(
                id = "rn13p",
                name = "Reno 13 Pro",
                series = "reno",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCm9GJ6jtYD5uLsyh-KMdngv96XomWuvYSWtuevfMgDK_itfKPa8MqEbH4pM3EUZze8k3hwQKFrF2ba5SF5vYbZ5Umfu-vJbaSghz9ENaqo0j-s2cCu37rmML4UhlXf_2apRCPfFJaehDzt6_oz9rox34nQTXOkjdG8osl0twlRjBkkvLoY1Jf6-v5nxDu6nnbnivtdBTfwovpHqJx4BV_1pgbLNEl7iIARdQC9yCs",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-reno13p"
            ),
            OppoModelCardItem(
                id = "rn15c",
                name = "Reno15c 5G",
                series = "reno",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCuEyvrFkkjURIMGF1Cg5KyEJlweGhBIzMVw7Z0B4BFxQrGyDYUaD-FocBBiE2yFKk89mCx1yDOEo7JAQthLO26HpZxrY8BlyjGnkKbeO0Iik4xg7oHrRVvo-LgD_Aque6MKHKcuxHnmk9aAJEeS4XQHtMSYQUNSxPpCFKW7PbWOBpcTuz7fxxr3MCqUqjhWlq-jbZwpEJQRzFONvAYrS0wulwhziVey2IEg59_Bz-V",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-reno15c-5g"
            ),
            OppoModelCardItem(
                id = "rn15",
                name = "Reno15 5G",
                series = "reno",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrA3lZ--Ki8ayRQMXrLvEe_V3SR3nHQY0uNkwxOGLt7PJj9Peol85QzI3J6HrENJWH9lYxj9fRiHyLV-mit6xksKRPHfJdZsWjXmMoPfk4huuAp35YX0PIpX9TWtjn6xqP7wdL-htB8nUHmVs999zctfJW4-ICHLqf1Z5krJlmWTNWUlcgp8QHmyWOdbVKOKxoUBkf9j-QoUbcJo9DGUVLTID2OcTti5n26FylnIbg",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-reno15-5g"
            ),
            OppoModelCardItem(
                id = "rn15p",
                name = "Reno15 Pro 5G",
                series = "reno",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBQWSGWOcOy1eV5SvLoxiMnoSCCFdbdJ5pwZFN3lD36qEqKwxvokbO9iycxoLi8SLv6sIjDI0kPyZ9SSg5nnbrIkENBkx7xfSL0A01yOhdIL17QxvGQWpI7knxfG4-D2a9aGOIoTuJfL1xmKWEYkFuerFchDMDSQDLXu5Yv9CVFcq9Dogmu3w1AZbUwKz1TbVI5ikL4G8L4JWY8PWzFU0q8t-jXmWi9DdCCtEElcMH-",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-reno15-pro-5g"
            ),
            OppoModelCardItem(
                id = "rn16c",
                name = "Reno16c 5G",
                series = "reno",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDkzPS2pibzUHelWmA9PbWLrmzrmRV8w9VJjXkOOq5mh7-OGMQBK35fhDFwAL6EucC7zsjG16RJ7y4qeU5Z4alvakdC2M9klZGgX4s5CnvmG1bbqkVvmodeLyGoMXl2ip9yubaBj5NiExZgbP8OVpbE4wdvYgZgmB7XHKdYLrzdg-sY7HizWLxuxuyMOWH7Y1evUFpoZChtyyzD-FH1WnLaxUMcNANGXqsLftji-nCJ",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-reno16c-5g"
            ),
            OppoModelCardItem(
                id = "rn16",
                name = "Reno16 5G",
                series = "reno",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCm9GJ6jtYD5uLsyh-KMdngv96XomWuvYSWtuevfMgDK_itfKPa8MqEbH4pM3EUZze8k3hwQKFrF2ba5SF5vYbZ5Umfu-vJbaSghz9ENaqo0j-s2cCu37rmML4UhlXf_2apRCPfFJaehDzt6_oz9rox34nQTXOkjdG8osl0twlRjBkkvLoY1Jf6-v5nxDu6nnbnivtdBTfwovpHqJx4BV_1pgbLNEl7iIARdQC9yCs",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-reno16-5g"
            ),
            OppoModelCardItem(
                id = "fn3flip",
                name = "Find N3 Flip",
                series = "find",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrD1i_WOQSjVkf5DwtbVz81jJwN4r6MK7fsK6XoM5wXAmEZxS7sr9OLVFdwaFlu2XXI1J9cC7VkExo2zFkGU6I8KO2slpWnOeAkQtRCkk6-mG8LhO4Ei03w48lY1E_fmv83thKSPgwJvhjlLyVXfilDEY_piwQLAJcanIg8VeMbSMPZmTIazT-40aYefR-3h0xonDLegW9URvf_jKbkJH3TN_xsFhK573K41Wy_aLww",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-oppo-findn3flip"
            ),
            OppoModelCardItem(
                id = "fx8",
                name = "Find X8",
                series = "find",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrCuEyvrFkkjURIMGF1Cg5KyEJlweGhBIzMVw7Z0B4BFxQrGyDYUaD-FocBBiE2yFKk89mCx1yDOEo7JAQthLO26HpZxrY8BlyjGnkKbeO0Iik4xg7oHrRVvo-LgD_Aque6MKHKcuxHnmk9aAJEeS4XQHtMSYQUNSxPpCFKW7PbWOBpcTuz7fxxr3MCqUqjhWlq-jbZwpEJQRzFONvAYrS0wulwhziVey2IEg59_Bz-V",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-2026-fx8"
            ),
            OppoModelCardItem(
                id = "fx8pro",
                name = "Find X8 Pro",
                series = "find",
                imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBQWSGWOcOy1eV5SvLoxiMnoSCCFdbdJ5pwZFN3lD36qEqKwxvokbO9iycxoLi8SLv6sIjDI0kPyZ9SSg5nnbrIkENBkx7xfSL0A01yOhdIL17QxvGQWpI7knxfG4-D2a9aGOIoTuJfL1xmKWEYkFuerFchDMDSQDLXu5Yv9CVFcq9Dogmu3w1AZbUwKz1TbVI5ikL4G8L4JWY8PWzFU0q8t-jXmWi9DdCCtEElcMH-",
                imageRes = R.drawable.phone_oppo,
                listingId = "demo-2026-fx8pro"
            )
        )
    }

    val catalogVersion = DemoCatalog.catalogVersion
    val oppoModels = remember(catalogVersion) {
        val mappedFallback = fallbackOppoModels.map { f ->
            com.phonerental.app.data.local.DynamicBrandPhoneItem(
                id = f.id,
                brand = "Oppo",
                name = f.name,
                imageUrl = f.imageUrl,
                imageRes = f.imageRes,
                listingId = f.listingId
            )
        }
        val liveItems = DemoCatalog.getBrandModels("Oppo", mappedFallback)
        liveItems.map { item ->
            val m = item.name.lowercase()
            val ser = when {
                m.contains("find") -> "find"
                m.contains("reno") -> "reno"
                m.contains(" f") || m.startsWith("f") -> "f"
                m.contains(" a") || m.startsWith("a") -> "a"
                else -> "find"
            }
            OppoModelCardItem(
                id = item.id,
                name = item.name,
                series = ser,
                imageUrl = item.imageUrl,
                imageRes = item.imageRes,
                listingId = item.listingId,
                monthlyRent = item.monthlyRent,
                dailyRent = item.dailyRent,
                deposit = item.deposit,
                ramOptions = item.ramOptions,
                storageOptions = item.storageOptions,
                colorOptions = item.colorOptions
            )
        }
    }

    val filteredModels = remember(searchQuery, selectedSeries, oppoModels) {
        val q = searchQuery.trim().lowercase()
        oppoModels.filter { model ->
            val matchesSeries = (selectedSeries == "all") || (model.series == selectedSeries)
            val matchesQuery = q.isEmpty() || model.name.lowercase().contains(q)
            matchesSeries && matchesQuery
        }
    }

    val seriesTabs = remember {
        listOf(
            "all" to "All Models",
            "find" to "Find Series",
            "reno" to "Reno Series",
            "f" to "F Series",
            "a" to "A Series"
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = OppoSurfaceBackground,
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    // Header Bar (h-16 px-4 flex items-center justify-between)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onBack() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Go back",
                                    tint = OppoTextDark,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Text(
                                text = "Explore",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OppoTextDark,
                                letterSpacing = (-0.2).sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onNotifications() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color(0xFF3D4A42),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Search & Series Filters
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Structured Search Bar
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = OppoSurfaceBackground,
                            border = BorderStroke(
                                1.dp,
                                if (searchQuery.isNotEmpty()) OppoGreenPrimary.copy(alpha = 0.55f)
                                else Color(0xFFE2E8F0)
                            ),
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(OppoGreenPrimary.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Search,
                                        contentDescription = "Search",
                                        tint = OppoGreenPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.weight(1f),
                                    textStyle = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = OppoTextDark
                                    ),
                                    singleLine = true,
                                    decorationBox = { innerTextField ->
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search Oppo models, series or specs...",
                                                fontSize = 13.5.sp,
                                                color = Color(0xFF6D7A72),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                )

                                if (searchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(OppoSurfaceLow)
                                            .clickable { searchQuery = "" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = OppoTextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Series Quick Filter Floating Cards
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(seriesTabs) { (seriesKey, seriesLabel) ->
                                val isSelected = selectedSeries == seriesKey
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) OppoGreenPrimary else Color.White,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) OppoGreenPrimary else Color(0xFFE2E8F0)
                                    ),
                                    shadowElevation = if (isSelected) 4.dp else 2.dp,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clickable { selectedSeries = seriesKey }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = seriesLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else OppoTextDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = OppoSurfaceBackground,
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
                    // Explore (Active Emerald Green)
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
                            tint = OppoGreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Explore",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OppoGreenPrimary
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
                            tint = Color(0xFF3D4A42),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Devices",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF3D4A42)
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
                            tint = Color(0xFF3D4A42),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Profile",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF3D4A42)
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(OppoSurfaceLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = null,
                                tint = Color(0xFF6D7A72),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "No Oppo models found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OppoTextDark
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "We couldn't find any phone matching your search. Try checking for typos or clear filters.",
                            fontSize = 12.sp,
                            color = Color(0xFF3D4A42),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 280.dp)
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                searchQuery = ""
                                selectedSeries = "all"
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OppoGreenPrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "View All Devices",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                // Device Catalog 2-Column Grid (grid grid-cols-2 gap-3.5)
                items(filteredModels.chunked(2)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (i in 0 until 2) {
                            if (i < rowItems.size) {
                                OppoModelCard(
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
private fun OppoModelCard(
    model: OppoModelCardItem,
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
            // w-full h-40 flex items-center justify-center overflow-hidden mb-3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val _version = DemoCatalog.catalogVersion
                val dynamicUrl = DemoCatalog.getDynamicImageUrl("Oppo", model.name)
                    ?: DemoCatalog.getDynamicImageUrl("oppo", model.name)
                val localRes = DemoCatalog.getLocalDrawableForModel(LocalContext.current, "oppo", model.name)
                val imageSource: Any = if (!dynamicUrl.isNullOrBlank()) {
                    com.phonerental.app.util.ImageUrlResolver.toHdUrl(dynamicUrl)
                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                    localRes
                } else if (model.imageUrl.isNotBlank() && !model.imageUrl.contains("googleusercontent")) {
                    com.phonerental.app.util.ImageUrlResolver.toHdUrl(model.imageUrl)
                } else {
                    DemoCatalog.getServerImageUrl("oppo", model.name)
                }

                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageSource)
                        .crossfade(true)
                        .size(coil.size.Size.ORIGINAL)
                        .precision(coil.size.Precision.EXACT)
                        .allowHardware(true)
                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_oppo)
                        .error(if (localRes != 0) localRes else R.drawable.phone_oppo)
                        .build(),
                    contentDescription = model.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            // text-sm font-semibold text-gray-900 truncate
            Text(
                text = model.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827),
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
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
                    color = OppoGreenPrimary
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
