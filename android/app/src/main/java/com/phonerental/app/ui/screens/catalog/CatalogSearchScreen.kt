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

    LaunchedEffect(query) { viewModel.searchCatalog(query) }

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
            if (catalog.isEmpty()) {
                LoadingBox()
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(catalog) { model ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onModelSelected(model) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(model.image_url ?: DemoCatalog.getServerImageUrl(model.brand, model.model))
                                        .crossfade(true)
                                        .placeholder(R.drawable.phone_placeholder)
                                        .error(R.drawable.phone_placeholder)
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
