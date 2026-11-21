package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Smartphone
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
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.ImageUrlResolver
import kotlinx.coroutines.launch

@Composable
fun DeviceDetailsVariantScreen(
    brand: String,
    model: String,
    onBack: () -> Unit,
    onContinueToMcq: (ram: String, storage: String, color: String, rent: Double) -> Unit,
    onNotifications: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        DemoCatalog.loadCatalogInBackground()
    }

    val catalogVersion = DemoCatalog.catalogVersion
    // Lookup specifications & variants from catalog
    val specs = remember(brand, model, catalogVersion) {
        DemoCatalog.getPhoneSpecsForModel(brand, model)
    }

    // Dynamic Options
    val ramOptions = remember(specs) {
        if (specs.ramOptions.isNotEmpty()) specs.ramOptions else listOf("8 GB", "12 GB")
    }
    val storageOptions = remember(specs) {
        if (specs.storageOptions.isNotEmpty()) specs.storageOptions else listOf("128 GB", "256 GB")
    }
    val colorOptions = remember(specs) {
        if (specs.colorOptions.isNotEmpty()) specs.colorOptions else listOf("Silver Ash", "Mirage Blue", "Carbon Black")
    }

    var selectedRam by remember { mutableStateOf("") }
    var selectedStorage by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf("") }
    var attemptedSubmit by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(ramOptions) {
        if (selectedRam.isBlank() || selectedRam !in ramOptions) {
            selectedRam = ramOptions.firstOrNull() ?: ""
        }
    }
    LaunchedEffect(storageOptions) {
        if (selectedStorage.isBlank() || selectedStorage !in storageOptions) {
            selectedStorage = storageOptions.firstOrNull() ?: ""
        }
    }
    LaunchedEffect(colorOptions) {
        if (selectedColor.isBlank() || selectedColor !in colorOptions) {
            selectedColor = colorOptions.firstOrNull() ?: ""
        }
    }

    // Dynamic rent calculation
    val baseRent = remember(specs, selectedStorage, selectedRam) {
        val base = if (specs.baseMonthlyRent > 0) specs.baseMonthlyRent else 1500.0
        val storageBump = when {
            selectedStorage.contains("256", ignoreCase = true) -> 200.0
            selectedStorage.contains("512", ignoreCase = true) -> 400.0
            selectedStorage.contains("1 TB", ignoreCase = true) -> 700.0
            else -> 0.0
        }
        val ramBump = when {
            selectedRam.contains("12", ignoreCase = true) -> 150.0
            selectedRam.contains("16", ignoreCase = true) -> 300.0
            else -> 0.0
        }
        base + storageBump + ramBump
    }

    val totalFiveMonthLease = baseRent * 5

    Scaffold(
        topBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "Device Details",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onNotifications),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(22.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = {
                            if (selectedRam.isBlank() || selectedStorage.isBlank() || selectedColor.isBlank()) {
                                attemptedSubmit = true
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(0)
                                }
                            } else {
                                onContinueToMcq(selectedRam, selectedStorage, selectedColor, baseRent)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00BFA5)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Continue to MCQ Diagnostics",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 0. DEVICE PREVIEW HEADER CARD (Sync with Admin Portal Master Device)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val context = LocalContext.current
                    val dynUrl = DemoCatalog.getDynamicImageUrl(brand, model)
                    val localRes = DemoCatalog.getLocalDrawableForModel(context, brand, model)
                    val rawSource: Any = if (!dynUrl.isNullOrBlank()) {
                        dynUrl
                    } else if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
                        localRes
                    } else {
                        DemoCatalog.getServerImageUrl(brand, model)
                    }
                    val imageSource: Any = if (rawSource is String) {
                        ImageUrlResolver.resolve(rawSource)
                    } else {
                        rawSource
                    }

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageSource)
                                .crossfade(true)
                                .placeholder(if (localRes != 0) localRes else R.drawable.phone_placeholder)
                                .error(if (localRes != 0) localRes else R.drawable.phone_placeholder)
                                .build(),
                            contentDescription = "$brand $model",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = brand.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF00BFA5),
                                letterSpacing = 0.5.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFECFDF5))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Live Catalog",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669)
                                )
                            }
                        }

                        Text(
                            text = if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "₹${specs.baseMonthlyRent.toInt()}/mo",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Daily: ₹${specs.baseDailyRent.toInt()}",
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "• Deposit: ₹${specs.securityDeposit.toInt()}",
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }

            // HEADING
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Tell us more about your device?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Please answer a few questions about your device to calculate your real-time monthly rental yield.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B),
                    lineHeight = 17.sp
                )
            }

            // QUESTION 1: RAM
            VariantQuestionGroup(
                title = "What is the RAM capacity of your device?",
                subtitle = "Select the official RAM variant of your smartphone.",
                options = ramOptions,
                selectedOption = selectedRam,
                hasError = attemptedSubmit && selectedRam.isBlank(),
                onSelectOption = { selectedRam = it }
            )

            // QUESTION 2: INTERNAL STORAGE
            VariantQuestionGroup(
                title = "What is the internal storage capacity?",
                subtitle = "Select the built-in storage size.",
                options = storageOptions,
                selectedOption = selectedStorage,
                hasError = attemptedSubmit && selectedStorage.isBlank(),
                onSelectOption = { selectedStorage = it }
            )

            // QUESTION 3: COLOR
            VariantQuestionGroup(
                title = "What color is your device?",
                subtitle = "Select the original factory color of your phone.",
                options = colorOptions,
                selectedOption = selectedColor,
                hasError = attemptedSubmit && selectedColor.isBlank(),
                onSelectOption = { selectedColor = it }
            )

            // DYNAMIC VARIANT RENT CALCULATION CARD (Matching Stitch Screen)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Dynamic Variant Rent Calculation",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Base Retail Tier Rent:",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = "₹${baseRent.toInt()}/mo",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFF1F5F9))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NET MONTHLY PAYOUT TO YOU",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00BFA5),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "₹${baseRent.toInt()}",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = " / month",
                                    fontSize = 13.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "5-Month Total Lease",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${totalFiveMonthLease.toInt()}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun VariantQuestionGroup(
    title: String,
    subtitle: String,
    options: List<String>,
    selectedOption: String,
    hasError: Boolean = false,
    onSelectOption: (String) -> Unit
) {
    Surface(
        color = if (hasError) Color(0xFFFEF2F2) else Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (hasError) 1.5.dp else 0.dp, if (hasError) Color(0xFFDC2626) else Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (hasError) 10.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (hasError) Color(0xFFDC2626) else Color(0xFF0F172A)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = if (hasError) Color(0xFFB91C1C) else Color(0xFF64748B)
            )
            if (hasError) {
                Text(
                    text = "⚠️ Please select an option to continue",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectOption(option) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Radio circle
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, if (isSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1), CircleShape)
                                .background(if (isSelected) Color(0xFF0F172A) else Color.White)
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Text(
                            text = option,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = Color(0xFF0F172A)
                        )
                    }
                }
            }
        }
    }
}
}

