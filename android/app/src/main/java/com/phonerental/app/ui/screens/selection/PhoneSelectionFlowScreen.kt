package com.phonerental.app.ui.screens.selection

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.phonerental.app.R
import com.phonerental.app.domain.model.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneSelectionFlowScreen(
    onBackToMain: () -> Unit,
    onConfirmSelection: (PhoneModelOption, PhoneSpecVariant, Int) -> Unit = { _, _, _ -> },
    viewModel: PhoneSelectionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        com.phonerental.app.data.local.DemoCatalog.loadCatalogInBackground()
    }

    // Handle Android system back button & gestures
    BackHandler(enabled = uiState !is RentalFlowUiState.PhoneCard) {
        viewModel.onIntent(RentalFlowIntent.NavigateBack)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (uiState) {
                                is RentalFlowUiState.PhoneCard -> "Smartphone Rental"
                                is RentalFlowUiState.CompanyList -> "Select Manufacturer"
                                is RentalFlowUiState.SeriesList -> "Select Series"
                                is RentalFlowUiState.VariantSelection -> "Configure & Book"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "Multi-Step Drill-Down Flow",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (uiState is RentalFlowUiState.PhoneCard) {
                                onBackToMain()
                            } else {
                                viewModel.onIntent(RentalFlowIntent.NavigateBack)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextDark
                        )
                    }
                },
                actions = {
                    if (uiState !is RentalFlowUiState.PhoneCard) {
                        TextButton(onClick = { viewModel.onIntent(RentalFlowIntent.ResetFlow) }) {
                            Text("Reset", color = BrandBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Interactive Breadcrumb Trail
            BreadcrumbBar(uiState = uiState, onStepClick = { stepIndex ->
                when (stepIndex) {
                    0 -> viewModel.onIntent(RentalFlowIntent.ResetFlow)
                    1 -> if (uiState is RentalFlowUiState.SeriesList || uiState is RentalFlowUiState.VariantSelection) {
                        viewModel.onIntent(RentalFlowIntent.OpenPhoneSelection)
                    }
                }
            })

            // Animated transitions between drill-down steps
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    fadeIn(animationSpec = tween(250)) + slideInHorizontally(
                        animationSpec = tween(300),
                        initialOffsetX = { fullWidth -> fullWidth / 4 }
                    ) togetherWith fadeOut(animationSpec = tween(200)) + slideOutHorizontally(
                        animationSpec = tween(250),
                        targetOffsetX = { fullWidth -> -fullWidth / 4 }
                    )
                },
                label = "RentalDrillDownAnimation",
                modifier = Modifier.fillMaxSize()
            ) { state ->
                when (state) {
                    is RentalFlowUiState.PhoneCard -> {
                        InitialPhoneCardStep(
                            onSelectPhone = { viewModel.onIntent(RentalFlowIntent.OpenPhoneSelection) }
                        )
                    }
                    is RentalFlowUiState.CompanyList -> {
                        CompanySelectionStep(
                            companies = state.companies,
                            onCompanySelected = { viewModel.onIntent(RentalFlowIntent.SelectCompany(it)) }
                        )
                    }
                    is RentalFlowUiState.SeriesList -> {
                        SeriesSelectionStep(
                            company = state.company,
                            seriesList = state.series,
                            onSeriesSelected = { viewModel.onIntent(RentalFlowIntent.SelectSeries(it)) }
                        )
                    }
                    is RentalFlowUiState.VariantSelection -> {
                        VariantSelectionStep(
                            state = state,
                            onSelectModel = { viewModel.onIntent(RentalFlowIntent.SelectModel(it)) },
                            onSelectStorage = { viewModel.onIntent(RentalFlowIntent.SelectStorage(it)) },
                            onSelectColor = { viewModel.onIntent(RentalFlowIntent.SelectColor(it)) },
                            onSelectDuration = { viewModel.onIntent(RentalFlowIntent.SelectDuration(it)) },
                            onBookNow = {
                                onConfirmSelection(state.model, state.selectedVariant, state.selectedDurationMonths)
                            }
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// BREADCRUMB PROGRESS BAR
// -------------------------------------------------------------
@Composable
private fun BreadcrumbBar(
    uiState: RentalFlowUiState,
    onStepClick: (Int) -> Unit
) {
    Surface(
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BreadcrumbChip(title = "Phone", isActive = true, isSelected = uiState is RentalFlowUiState.PhoneCard) {
                onStepClick(0)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSubtle, modifier = Modifier.size(12.dp))

            val companyName = when (uiState) {
                is RentalFlowUiState.SeriesList -> uiState.company.name
                is RentalFlowUiState.VariantSelection -> uiState.company.name
                else -> null
            }
            BreadcrumbChip(
                title = companyName ?: "Company",
                isActive = uiState !is RentalFlowUiState.PhoneCard,
                isSelected = uiState is RentalFlowUiState.CompanyList
            ) {
                if (companyName != null) onStepClick(1)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSubtle, modifier = Modifier.size(12.dp))

            val seriesName = when (uiState) {
                is RentalFlowUiState.VariantSelection -> uiState.series.name.replace(" Series", "")
                else -> null
            }
            BreadcrumbChip(
                title = seriesName ?: "Series",
                isActive = uiState is RentalFlowUiState.SeriesList || uiState is RentalFlowUiState.VariantSelection,
                isSelected = uiState is RentalFlowUiState.SeriesList
            ) {}
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSubtle, modifier = Modifier.size(12.dp))

            BreadcrumbChip(
                title = "Variant",
                isActive = uiState is RentalFlowUiState.VariantSelection,
                isSelected = uiState is RentalFlowUiState.VariantSelection
            ) {}
        }
    }
}

@Composable
private fun BreadcrumbChip(
    title: String,
    isActive: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) BrandBlue.copy(alpha = 0.12f) else Color.Transparent,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(enabled = isActive, onClick = onClick)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) BrandBlue else if (isActive) TextDark else TextSubtle,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

// -------------------------------------------------------------
// STEP 0: INITIAL "PHONE" SELECTION HERO CARD
// -------------------------------------------------------------
@Composable
private fun InitialPhoneCardStep(
    onSelectPhone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Welcome to PhoneRent",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = BrandBlue,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Choose Your Dream Smartphone",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextDark,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Drill down through verified brands, series & storage variants with flexible monthly rentals.",
            fontSize = 13.sp,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Prominent Hero Card
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.dp, Brush.linearGradient(listOf(BrandBlue, BrandCyan))),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectPhone() }
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SoftBluePill,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "START DRILL-DOWN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftBlueText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = SuccessBadgeBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(SuccessGreen))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("35+ MODELS LIVE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Centered Product Illustration
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(BrandBlue.copy(alpha = 0.15f), Color.Transparent)))
                    )
                    val flowContext = LocalContext.current
                    val flowCatalogVersion = com.phonerental.app.data.local.DemoCatalog.catalogVersion
                    val heroImageSource = remember(flowCatalogVersion) {
                        com.phonerental.app.data.local.DemoCatalog.resolveCardImageSource(flowContext, "Apple", "iPhone 16 Pro")
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(flowContext)
                            .data(heroImageSource)
                            .size(540)
                            .crossfade(100)
                            .allowHardware(true)
                            .placeholder(R.drawable.phone_apple)
                            .error(R.drawable.phone_apple)
                            .build(),
                        contentDescription = "Smartphone",
                        modifier = Modifier.size(160.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Smartphones & Flagships",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "Apple, Samsung Galaxy, Google Pixel & OnePlus",
                    fontSize = 13.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = BorderLight)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Starting from", fontSize = 11.sp, color = TextMuted)
                        Text("₹1,499 /month", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = BrandBlue)
                    }

                    Button(
                        onClick = onSelectPhone,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                    ) {
                        Text("Select Phone", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Perks row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PerkBadge(icon = Icons.Default.Security, text = "Full Insurance")
            PerkBadge(icon = Icons.Default.LocalShipping, text = "Doorstep Delivery")
            PerkBadge(icon = Icons.Default.Cached, text = "Free Upgrades")
        }
    }
}

@Composable
private fun PerkBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextDark)
    }
}

// -------------------------------------------------------------
// STEP 1: COMPANY / MANUFACTURER SELECTION
// -------------------------------------------------------------
@Composable
private fun CompanySelectionStep(
    companies: List<PhoneCompany>,
    onCompanySelected: (PhoneCompany) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Step 1 of 3", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
            Text("Select Smartphone Brand", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
            Text("Tap your preferred manufacturer to explore all available series.", fontSize = 13.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(companies) { company ->
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCompanySelected(company) }
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(company.primaryColorHex).copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = company.iconDrawableRes),
                            contentDescription = company.name,
                            modifier = Modifier.size(46.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(company.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = SoftBluePill,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    "${company.totalModelsAvailable} Models",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftBlueText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(company.tagline, fontSize = 12.sp, color = TextDark.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
                        Text(company.origin, fontSize = 11.sp, color = TextMuted)
                    }

                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next",
                        tint = BrandBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STEP 2: SERIES & GENERATION SELECTION
// -------------------------------------------------------------
@Composable
private fun SeriesSelectionStep(
    company: PhoneCompany,
    seriesList: List<PhoneSeries>,
    onSeriesSelected: (PhoneSeries) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Step 2 of 3 • ${company.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
            Text("Select ${company.name} Series", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
            Text("Select the generation to view models and storage options.", fontSize = 13.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(seriesList) { series ->
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeriesSelected(series) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(LightBg),
                        contentAlignment = Alignment.Center
                    ) {
                        val flowCtx = LocalContext.current
                        val _version = com.phonerental.app.data.local.DemoCatalog.catalogVersion
                        val resolvedSeriesSource = remember(company.id, company.name, series.name, series.imageUrl, _version) {
                            com.phonerental.app.data.local.DemoCatalog.resolveCardImageSource(
                                flowCtx,
                                company.name,
                                series.name,
                                series.imageUrl
                            )
                        }

                        AsyncImage(
                            model = ImageRequest.Builder(flowCtx)
                                .data(resolvedSeriesSource)
                                .size(240)
                                .crossfade(100)
                                .allowHardware(true)
                                .allowRgb565(true)
                                .placeholder(R.drawable.phone_placeholder)
                                .error(R.drawable.phone_placeholder)
                                .build(),
                            contentDescription = series.name,
                            modifier = Modifier.size(56.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(series.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            if (series.badge != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = AlertLight,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        series.badge,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AlertDark,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(series.generation, fontSize = 12.sp, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Starts at ", fontSize = 11.sp, color = TextMuted)
                            Text("₹${series.startingMonthlyRent.toInt()}/mo", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                            Text(" • ${series.releaseYear}", fontSize = 11.sp, color = TextSubtle)
                        }
                    }

                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next",
                        tint = BrandBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STEP 3: MODEL & SPECIFICATION / VARIANT SELECTION
// -------------------------------------------------------------
@Composable
private fun VariantSelectionStep(
    state: RentalFlowUiState.VariantSelection,
    onSelectModel: (PhoneModelOption) -> Unit,
    onSelectStorage: (Int) -> Unit,
    onSelectColor: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onBookNow: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Step Header
        item {
            Text("Step 3 of 3 • ${state.series.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
            Text(state.model.displayName, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
            Text("Customize storage, color & tenure for your monthly rental plan.", fontSize = 13.sp, color = TextMuted)
        }

        // 1. Available Models Carousel / Tabs
        if (state.availableModels.size > 1) {
            item {
                Text("Available Models in Series", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.availableModels) { modelOption ->
                        val isSelected = modelOption.id == state.model.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectModel(modelOption) },
                            label = { Text(modelOption.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandBlue,
                                selectedLabelColor = BrandWhite
                            )
                        )
                    }
                }
            }
        }

        // 2. Product Image & Key Specs Card
        item {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val detailContext = LocalContext.current
                    val _version = com.phonerental.app.data.local.DemoCatalog.catalogVersion
                    val resolvedModelSource = remember(state.company.id, state.company.name, state.model.name, state.model.imageUrl, _version) {
                        com.phonerental.app.data.local.DemoCatalog.resolveCardImageSource(
                            detailContext,
                            state.company.name,
                            state.model.name,
                            state.model.imageUrl
                        )
                    }

                    AsyncImage(
                        model = ImageRequest.Builder(detailContext)
                            .data(resolvedModelSource)
                            .size(540)
                            .crossfade(100)
                            .allowHardware(true)
                            .allowRgb565(true)
                            .placeholder(R.drawable.phone_placeholder)
                            .error(R.drawable.phone_placeholder)
                            .build(),
                        contentDescription = state.model.name,
                        modifier = Modifier
                            .size(170.dp)
                            .padding(vertical = 8.dp),
                        contentScale = ContentScale.Fit
                    )

                    Surface(
                        color = SuccessBadgeBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Condition: ${state.model.conditionGrade}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkGreenText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3 Specs Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SpecInfoBadge(icon = Icons.Outlined.Memory, title = "Processor", value = state.model.processorSpec)
                        SpecInfoBadge(icon = Icons.Outlined.Smartphone, title = "Display", value = state.model.screenSpec.take(13))
                        SpecInfoBadge(icon = Icons.Outlined.PhotoCamera, title = "Camera", value = state.model.cameraSpec.take(13))
                    }
                }
            }
        }

        // 3. Storage Selection Chips
        item {
            Text("Select Storage Capacity", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(8.dp))
            val storages = state.variants.map { it.storageGb }.distinct().sorted()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                storages.forEach { gb ->
                    val isSelected = state.selectedVariant.storageGb == gb
                    Surface(
                        color = if (isSelected) BrandBlue else SurfaceWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isSelected) BrandBlue else BorderLight),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectStorage(gb) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (gb >= 1024) "1 TB" else "$gb GB",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) BrandWhite else TextDark
                            )
                            Text(
                                text = "SSD NVMe",
                                fontSize = 10.sp,
                                color = if (isSelected) BrandWhite.copy(alpha = 0.8f) else TextMuted
                            )
                        }
                    }
                }
            }
        }

        // 4. Color Swatches
        item {
            Text("Select Color Variant", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(8.dp))
            val colors = state.variants.filter { it.storageGb == state.selectedVariant.storageGb }.map { it.colorName to it.colorHex }.distinct()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                colors.forEach { (name, hex) ->
                    val isSelected = state.selectedVariant.colorName == name
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandBlue else BorderLight),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectColor(name) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(1.dp, BorderHover, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = name.split(" ").last(),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = TextDark,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 5. Rental Tenure / Duration Selector (3, 6, 12 Months)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Select Rental Duration", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Surface(color = AlertLight, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        "${state.discountPercent}% OFF APPLIED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlertDark,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DurationPill(months = 3, label = "3 Months", discount = "10% Off", isSelected = state.selectedDurationMonths == 3) {
                    onSelectDuration(3)
                }
                DurationPill(months = 6, label = "6 Months", discount = "15% Off", isSelected = state.selectedDurationMonths == 6) {
                    onSelectDuration(6)
                }
                DurationPill(months = 12, label = "12 Months", discount = "20% Off", isSelected = state.selectedDurationMonths == 12) {
                    onSelectDuration(12)
                }
            }
        }

        // 6. Live Calculated Price Breakdown Card
        item {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Rental Summary & Price Lock-In", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Spacer(modifier = Modifier.height(12.dp))

                    PriceBreakdownRow(title = "Monthly Rent (${state.selectedDurationMonths} mos tenure)", value = "₹${state.calculatedMonthlyRent.toInt()}/mo", isBold = true)
                    PriceBreakdownRow(title = "Daily Equivalent", value = "₹${(state.calculatedMonthlyRent / 30).toInt()}/day")
                    PriceBreakdownRow(title = "Refundable Security Deposit", value = "₹${state.calculatedSecurityDeposit.toInt()}", isGreen = true)
                    PriceBreakdownRow(title = "Doorstep Handover Delivery", value = "FREE", isGreen = true)

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Monthly Payable", fontSize = 12.sp, color = TextMuted)
                            Text("₹${state.calculatedMonthlyRent.toInt()}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = BrandBlue)
                        }

                        Button(
                            onClick = onBookNow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                        ) {
                            Text("Proceed to Book", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DurationPill(
    months: Int,
    label: String,
    discount: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) BrandBlue else SurfaceWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isSelected) BrandBlue else BorderLight),
        modifier = Modifier
            .weight(1f)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) BrandWhite else TextDark
            )
            Text(
                text = discount,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) BrandWhite.copy(alpha = 0.9f) else SuccessGreen
            )
        }
    }
}

@Composable
private fun SpecInfoBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String) {
    Column(
        modifier = Modifier
            .width(96.dp)
            .background(LightBg, RoundedCornerShape(10.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(title, fontSize = 9.sp, color = TextMuted)
        Text(value, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark, maxLines = 1)
    }
}

@Composable
private fun PriceBreakdownRow(
    title: String,
    value: String,
    isBold: Boolean = false,
    isGreen: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = 12.sp, color = TextDark)
        Text(
            value,
            fontSize = 12.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = if (isGreen) SuccessGreen else if (isBold) BrandBlue else TextDark
        )
    }
}

// -------------------------------------------------------------
// COMPOSE PREVIEWS FOR ALL 4 DRILL-DOWN STEPS
// -------------------------------------------------------------
@Preview(showBackground = true, name = "Step 0 - Phone Hero Card")
@Composable
fun PreviewInitialPhoneCard() {
    PhoneRentalTheme {
        InitialPhoneCardStep(onSelectPhone = {})
    }
}

@Preview(showBackground = true, name = "Step 1 - Company Selection Grid")
@Composable
fun PreviewCompanySelection() {
    PhoneRentalTheme {
        CompanySelectionStep(
            companies = PhoneCatalogRepository.companies,
            onCompanySelected = {}
        )
    }
}

@Preview(showBackground = true, name = "Step 2 - Series Selection")
@Composable
fun PreviewSeriesSelection() {
    PhoneRentalTheme {
        val company = PhoneCatalogRepository.companies.first()
        SeriesSelectionStep(
            company = company,
            seriesList = PhoneCatalogRepository.getSeriesForCompany(company.id),
            onSeriesSelected = {}
        )
    }
}

@Preview(showBackground = true, name = "Step 3 - Variant & Pricing Configuration")
@Composable
fun PreviewVariantSelection() {
    PhoneRentalTheme {
        val company = PhoneCatalogRepository.companies.first()
        val series = PhoneCatalogRepository.getSeriesForCompany(company.id).first()
        val models = PhoneCatalogRepository.getModelsForSeries(series.id)
        val defaultModel = models.first()
        val variants = PhoneCatalogRepository.getVariantsForModel(defaultModel)

        VariantSelectionStep(
            state = RentalFlowUiState.VariantSelection(
                company = company,
                series = series,
                model = defaultModel,
                availableModels = models,
                variants = variants,
                selectedVariant = variants.first(),
                selectedDurationMonths = 3,
                calculatedMonthlyRent = 4023.0,
                calculatedSecurityDeposit = 15000.0,
                discountPercent = 10
            ),
            onSelectModel = {},
            onSelectStorage = {},
            onSelectColor = {},
            onSelectDuration = {},
            onBookNow = {}
        )
    }
}

