package com.phonerental.app.ui.screens.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Explore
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

data class SamsungModelCardItem(
    val id: String,
    val name: String,
    val series: String = "all",
    val imageFileName: String = "phone_samsung.png",
    val imageRes: Int = R.drawable.phone_samsung,
    val listingId: String
)

private val SamsungGreenPrimary = Color(0xFF006948)
private val SamsungSurfaceContainer = Color(0xFFEFF4FF)
private val SamsungSurfaceContainerHigh = Color(0xFFDCE9FF)
private val SamsungSurfaceContainerSolid = Color(0xFFE5EEFF)
private val SamsungTextDark = Color(0xFF0B1C30)
private val SamsungTextVariant = Color(0xFF3D4A42)
private val SamsungCardTitle = Color(0xFF1E293B)

@Composable
fun SamsungModelsScreen(
    onBack: () -> Unit,
    onModelClick: (String) -> Unit = {},
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSeries by remember { mutableStateOf("all") }

    val samsungModels = remember {
        listOf(
            SamsungModelCardItem(
                id = "a27",
                name = "Galaxy A27 5G",
                series = "a-series",
                imageFileName = "phone_samsung_a27_5g.png",
                listingId = "demo-samsung-a27-5g"
            ),
            SamsungModelCardItem(
                id = "a37",
                name = "Galaxy A37 5G",
                series = "a-series",
                imageFileName = "phone_samsung_a37_5g.png",
                listingId = "demo-samsung-a37-5g"
            ),
            SamsungModelCardItem(
                id = "a57",
                name = "Galaxy A57 5G",
                series = "a-series",
                imageFileName = "phone_samsung_a57_5g.png",
                listingId = "demo-samsung-a57-5g"
            ),
            SamsungModelCardItem(
                id = "f70p",
                name = "Galaxy F70 Pro 5G",
                series = "mf-series",
                imageFileName = "phone_samsung_f70_pro_5g.png",
                listingId = "demo-samsung-f70-pro-5g"
            ),
            SamsungModelCardItem(
                id = "m47",
                name = "Galaxy M47 5G",
                series = "mf-series",
                imageFileName = "phone_samsung_m47_5g.png",
                listingId = "demo-samsung-m47-5g"
            ),
            SamsungModelCardItem(
                id = "s24fe",
                name = "Galaxy S24 FE",
                series = "s-series",
                imageFileName = "phone_samsung_s24fe.png",
                listingId = "demo-2026-s24fe"
            ),
            SamsungModelCardItem(
                id = "s25",
                name = "Galaxy S25",
                series = "s-series",
                imageFileName = "phone_samsung_s25.png",
                listingId = "demo-2026-s25"
            ),
            SamsungModelCardItem(
                id = "s25p",
                name = "Galaxy S25+",
                series = "s-series",
                imageFileName = "phone_samsung_s25plus.png",
                listingId = "demo-2026-s25p"
            ),
            SamsungModelCardItem(
                id = "s25u",
                name = "Galaxy S25 Ultra",
                series = "s-series",
                imageFileName = "phone_samsung_s25u.png",
                listingId = "demo-2026-s25u"
            ),
            SamsungModelCardItem(
                id = "s26",
                name = "Galaxy S26",
                series = "s-series",
                imageFileName = "phone_samsung_s26.png",
                listingId = "demo-samsung-s26"
            ),
            SamsungModelCardItem(
                id = "s26p",
                name = "Galaxy S26+",
                series = "s-series",
                imageFileName = "phone_samsung_s26_plus.png",
                listingId = "demo-samsung-s26-plus"
            ),
            SamsungModelCardItem(
                id = "s26fe",
                name = "Galaxy S26 FE",
                series = "s-series",
                imageFileName = "phone_samsung_s26_fe.png",
                listingId = "demo-samsung-s26-fe"
            ),
            SamsungModelCardItem(
                id = "s26u",
                name = "Galaxy S26 Ultra",
                series = "s-series",
                imageFileName = "phone_samsung_s26_ultra.png",
                listingId = "demo-samsung-s26-ultra"
            ),
            SamsungModelCardItem(
                id = "zflip6",
                name = "Galaxy Z Flip 6",
                series = "z-series",
                imageFileName = "phone_samsung_zflip6.png",
                listingId = "demo-2026-zflip6"
            ),
            SamsungModelCardItem(
                id = "zflip8",
                name = "Galaxy Z Flip8",
                series = "z-series",
                imageFileName = "phone_samsung_z_flip8.png",
                listingId = "demo-samsung-z-flip8"
            ),
            SamsungModelCardItem(
                id = "zfold6",
                name = "Galaxy Z Fold 6",
                series = "z-series",
                imageFileName = "phone_samsung_zfold6.png",
                listingId = "demo-2026-zfold6"
            ),
            SamsungModelCardItem(
                id = "zfold8",
                name = "Galaxy Z Fold8",
                series = "z-series",
                imageFileName = "phone_samsung_z_fold8.png",
                listingId = "demo-samsung-z-fold8"
            ),
            SamsungModelCardItem(
                id = "zfold8u",
                name = "Galaxy Z Fold8 Ultra",
                series = "z-series",
                imageFileName = "phone_samsung_z_fold8_ultra.png",
                listingId = "demo-samsung-z-fold8-ultra"
            )
        )
    }

    val seriesFilters = listOf(
        "all" to "All",
        "s-series" to "Galaxy S Series",
        "z-series" to "Galaxy Z Series",
        "a-series" to "Galaxy A Series",
        "mf-series" to "Galaxy M/F Series"
    )

    val normalizedQuery = searchQuery.trim()
    val filteredModels = remember(normalizedQuery, selectedSeries) {
        samsungModels.filter { model ->
            val matchesSearch = normalizedQuery.isBlank() || model.name.contains(normalizedQuery, ignoreCase = true)
            val matchesSeries = selectedSeries == "all" || model.series == selectedSeries
            matchesSearch && matchesSeries
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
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
                                tint = SamsungTextDark,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Text(
                            text = "Explore",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SamsungTextDark,
                            letterSpacing = (-0.18).sp
                        )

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
                                    tint = SamsungTextVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-10).dp, y = 10.dp)
                                        .clip(CircleShape)
                                        .background(SamsungGreenPrimary)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(SamsungGreenPrimary)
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

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = CircleShape,
                        color = SamsungSurfaceContainer,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 14.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = SamsungTextVariant,
                                modifier = Modifier.size(20.dp)
                            )

                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.weight(1f),
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = SamsungTextDark
                                ),
                                singleLine = true,
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search Samsung models...",
                                            fontSize = 14.sp,
                                            color = SamsungTextVariant,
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
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { searchQuery = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = SamsungTextVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(seriesFilters) { (seriesKey, seriesLabel) ->
                            val isSelected = selectedSeries == seriesKey
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) SamsungGreenPrimary else SamsungSurfaceContainer,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .height(32.dp)
                                    .clickable { selectedSeries = seriesKey }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = seriesLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else SamsungTextVariant
                                    )
                                    if (seriesKey == "all") {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) Color.White.copy(alpha = 0.2f)
                                                    else SamsungSurfaceContainerHigh
                                                )
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = samsungModels.size.toString(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) Color.White else SamsungTextVariant
                                            )
                                        }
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
                color = Color.White.copy(alpha = 0.95f),
                modifier = Modifier.fillMaxWidth(),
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
                            tint = SamsungGreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Explore",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SamsungGreenPrimary
                        )
                    }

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
                            tint = SamsungTextVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Devices",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = SamsungTextVariant
                        )
                    }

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
                            tint = SamsungTextVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Profile",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = SamsungTextVariant
                        )
                    }
                }
            }
        },
        containerColor = Color.White
    ) { padding ->
        if (filteredModels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(SamsungSurfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = SamsungTextVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "No Galaxy phones found",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SamsungTextDark,
                    letterSpacing = (-0.18).sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Try checking for typos or searching by flagship series like \"S26\" or \"Fold\".",
                    fontSize = 12.sp,
                    color = SamsungTextVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 280.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = CircleShape,
                    color = SamsungSurfaceContainerSolid,
                    modifier = Modifier.clickable {
                        searchQuery = ""
                        selectedSeries = "all"
                    }
                ) {
                    Text(
                        text = "Clear filters",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SamsungTextDark,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Color.White),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredModels, key = { it.id }) { item ->
                    SamsungPhoneCard(
                        item = item,
                        onClick = { onModelClick(item.name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SamsungPhoneCard(
    item: SamsungModelCardItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(ImageUrlResolver.resolve("/images/phones/${item.imageFileName}"))
                        .crossfade(true)
                        .placeholder(R.drawable.phone_samsung)
                        .error(R.drawable.phone_samsung)
                        .build(),
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = SamsungCardTitle,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                letterSpacing = (-0.12).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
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
