package com.phonerental.app.ui.screens.catalog

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.remote.dto.PhoneModelDto
import com.phonerental.app.ui.components.AppTopBar
import com.phonerental.app.ui.components.LoadingBox
import com.phonerental.app.viewmodel.ListingViewModel

@Composable
fun CatalogSearchScreen(
    onModelSelected: (PhoneModelDto) -> Unit,
    viewModel: ListingViewModel = hiltViewModel()
) {
    var query by remember { mutableStateOf("") }
    val catalog by viewModel.catalog.collectAsState()
    val catalogVersion = DemoCatalog.catalogVersion

    LaunchedEffect(Unit) {
        DemoCatalog.loadCatalogInBackground(force = true)
        viewModel.searchCatalog("")
    }

    LaunchedEffect(query) { viewModel.searchCatalog(query) }

    val effectiveCatalog = remember(catalog, catalogVersion, query) {
        if (catalog.isNotEmpty()) {
            catalog
        } else if (DemoCatalog.dynamicBrandPhones.isNotEmpty()) {
            val list = DemoCatalog.dynamicBrandPhones.map { p ->
                val s = DemoCatalog.getPhoneSpecsForModel(p.brand, p.name)
                PhoneModelDto(
                    id = p.id,
                    brand = p.brand,
                    model = p.name,
                    category = "Flagship",
                    basePricePerDay = p.dailyRent,
                    baseMonthlyRent = p.monthlyRent,
                    securityDeposit = p.deposit,
                    imageUrl = p.imageUrl,
                    images = listOf(p.imageUrl),
                    ramOptions = s.ramOptions,
                    storageOptions = s.storageOptions,
                    colorOptions = s.colorOptions,
                    launch_year = 2026
                )
            }
            if (query.isBlank()) list else list.filter {
                it.brand.contains(query, ignoreCase = true) || it.model.contains(query, ignoreCase = true)
            }
        } else {
            emptyList()
        }
    }

    Scaffold(topBar = { AppTopBar("Phone Database") }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search brand or model") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            if (effectiveCatalog.isEmpty()) {
                LoadingBox()
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(effectiveCatalog) { model ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onModelSelected(model) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val context = LocalContext.current
                                val rawImage = model.imageUrl ?: model.image_url ?: DemoCatalog.getDynamicImageUrl(model.brand, model.model) ?: ""
                                val localRes = if (rawImage.isNotBlank() && !rawImage.startsWith("http")) {
                                    DemoCatalog.getDrawableForPath(context, rawImage)
                                } else {
                                    DemoCatalog.getLocalDrawableForModel(context, model.brand, model.model)
                                }
                                val imageSource: Any = if (rawImage.isNotBlank() && (rawImage.startsWith("http") || rawImage.startsWith("/images/"))) {
                                    com.phonerental.app.util.ImageUrlResolver.resolve(rawImage)
                                } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                                    localRes
                                } else if (rawImage.isNotBlank()) {
                                    com.phonerental.app.util.ImageUrlResolver.resolve(rawImage)
                                } else {
                                    DemoCatalog.getServerImageUrl(model.brand, model.model)
                                }

                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(imageSource)
                                        .crossfade(true)
                                        .placeholder(if (localRes != 0) localRes else R.drawable.phone_placeholder)
                                        .error(if (localRes != 0) localRes else R.drawable.phone_placeholder)
                                        .build(),
                                    contentDescription = "${model.brand} ${model.model}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("${model.brand} ${model.model}", fontWeight = FontWeight.SemiBold)
                                    model.launch_year?.let {
                                        Text("Launched $it", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
