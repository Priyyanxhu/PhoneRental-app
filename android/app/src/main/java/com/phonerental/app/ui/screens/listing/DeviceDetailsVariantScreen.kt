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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.ui.theme.*

@Composable
fun DeviceDetailsVariantScreen(
    brand: String,
    model: String,
    onBack: () -> Unit,
    onContinueToMcq: (ram: String, storage: String, color: String, rent: Double) -> Unit,
    onNotifications: () -> Unit = {}
) {
    // Lookup specifications & variants from catalog
    val specs = remember(brand, model) {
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

    var selectedRam by remember { mutableStateOf(ramOptions.firstOrNull() ?: "8 GB") }
    var selectedStorage by remember { mutableStateOf(storageOptions.firstOrNull() ?: "128 GB") }
    var selectedColor by remember { mutableStateOf(colorOptions.firstOrNull() ?: "Silver Ash") }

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
                            onContinueToMcq(selectedRam, selectedStorage, selectedColor, baseRent)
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // STEP 1 INDICATOR (Matching Stitch Screen: 8ace33c3285f4250a372ccaf0544d0eb)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step 1 of 3: Device Variants & Legal Form",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB)
                    )

                    Surface(
                        color = Color(0xFFEFF6FF),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "1 / 3",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Progress Bar (33% filled)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFE2E8F0))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.33f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF2563EB))
                    )
                }
            }

            // SELECTED DEVICE SUMMARY CARD
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE6FFFA)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Smartphone,
                            contentDescription = null,
                            tint = Color(0xFF00BFA5),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$model • $selectedStorage",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$selectedRam RAM • $selectedStorage Storage • $selectedColor",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }

                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )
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
                onSelectOption = { selectedRam = it }
            )

            // QUESTION 2: INTERNAL STORAGE
            VariantQuestionGroup(
                title = "What is the internal storage capacity?",
                subtitle = "Select the built-in storage size.",
                options = storageOptions,
                selectedOption = selectedStorage,
                onSelectOption = { selectedStorage = it }
            )

            // QUESTION 3: COLOR
            VariantQuestionGroup(
                title = "What color is your device?",
                subtitle = "Select the original factory color of your phone.",
                options = colorOptions,
                selectedOption = selectedColor,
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
    onSelectOption: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A)
        )
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(2.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                Surface(
                    color = if (isSelected) Color(0xFFF8FAFC) else SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                    ),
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
                                .border(
                                    width = if (isSelected) 5.dp else 1.5.dp,
                                    color = if (isSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1),
                                    shape = CircleShape
                                )
                                .background(Color.White)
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

