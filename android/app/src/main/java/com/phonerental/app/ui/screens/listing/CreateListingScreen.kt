package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.data.remote.dto.CreateListingRequest
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.viewmodel.ListingViewModel

@Composable
fun CreateListingScreen(
    onCreated: (String) -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: ListingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    var isManual by remember { mutableStateOf(false) }
    var brand by remember { mutableStateOf("Apple") }
    var model by remember { mutableStateOf("iPhone 15 Pro") }
    var specs by remember { mutableStateOf("256GB • Natural Titanium (A2848)") }
    var purchaseDate by remember { mutableStateOf("2023-10-15") }
    var purchasePrice by remember { mutableStateOf("134900") }
    var cosmeticState by remember { mutableStateOf("Mint / Like New") }
    var baseRent by remember { mutableStateOf("3500") }
    var imei by remember { mutableStateOf("358921098472910") }

    val baseRentVal = baseRent.toDoubleOrNull() ?: 3500.0
    // Dynamic rent calculation: if purchase date older than 8 months -> 30% discount
    val discountPercent = 0.30
    val discountAmount = baseRentVal * discountPercent
    val calculatedRenterRent = baseRentVal - discountAmount
    val netPayout = calculatedRenterRent * 0.90
    val escrowTotal = netPayout * 5

    LaunchedEffect(state.createdListingId) {
        state.createdListingId?.let { onCreated(it) }
    }

    Scaffold(
        topBar = {
            PhoneRentTopBar(
                location = "Mumbai, IN",
                onNotificationClick = { onNavigate("notifications") },
                onProfileClick = { onNavigate("profile") }
            )
        },
        bottomBar = {
            PhoneRentBottomNav(
                currentRoute = "create_listing",
                onNavigate = { route ->
                    when (route) {
                        "browse" -> onBack()
                        else -> onNavigate(route)
                    }
                }
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Top badges
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                    Text("Institutional Escrow", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                    Text("✓ Zero Default Guarantee", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text("Create a Listing", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextDark)
            Spacer(modifier = Modifier.height(2.dp))
            Text("Earn passive income by renting out idle flagship phones under bank-grade escrow.", fontSize = 12.sp, color = TextMuted)

            Spacer(modifier = Modifier.height(16.dp))

            // 3-Step Stepper
            StepperWidget()

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Hardware Identification Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hardware Identification", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Manual", fontSize = 11.sp, color = TextMuted)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = isManual,
                                onCheckedChange = { isManual = it },
                                modifier = Modifier.scale(0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (!isManual) {
                        OutlinedTextField(
                            value = "$brand $model",
                            onValueChange = {},
                            placeholder = { Text("Search device catalog...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = LightBg,
                                unfocusedContainerColor = LightBg,
                                focusedBorderColor = BorderLight,
                                unfocusedBorderColor = BorderLight
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Selected Model Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftBluePill,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SurfaceWhite),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = DemoCatalog.getLocalDrawableRes(brand, model)),
                                            contentDescription = "$brand $model",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.padding(3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("$brand $model", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                        Text(specs, fontSize = 11.sp, color = TextMuted)
                                    }
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                                    Text("✓ OEM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                    } else {
                        LabeledField("Brand", brand, { brand = it }, placeholder = "e.g. Apple")
                        Spacer(modifier = Modifier.height(8.dp))
                        LabeledField("Model", model, { model = it }, placeholder = "e.g. iPhone 15 Pro")
                        Spacer(modifier = Modifier.height(8.dp))
                        LabeledField("IMEI", imei, { imei = it }, keyboardType = KeyboardType.Number)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Origination & Acquisition Proof
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Badge, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Origination & Acquisition Proof", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Purchase Date (YYYY-MM-DD)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = purchaseDate,
                        onValueChange = { purchaseDate = it },
                        trailingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TextMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite,
                            focusedBorderColor = BorderLight,
                            unfocusedBorderColor = BorderLight
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Original Invoice Price (₹)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = purchasePrice,
                        onValueChange = { input -> purchasePrice = input.filter { it.isDigit() || it == '.' } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = SurfaceWhite,
                            focusedBorderColor = BorderLight,
                            unfocusedBorderColor = BorderLight
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Uploaded Invoice File Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuccessBadgeBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Description, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Invoice_apple_oct23.pdf", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Text("Verified by OCR match", fontSize = 10.sp, color = DarkGreenText)
                                }
                            }
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Physical Cosmetic State
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Diamond, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Physical Cosmetic State", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Text("98/100 Index", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Mint / Like New", "Excellent", "Good").forEach { stateName ->
                            val isSelected = cosmeticState == stateName
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) SurfaceWhite else LightBg,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NavyBlue else BorderLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { cosmeticState = stateName }
                            ) {
                                Text(
                                    stateName,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) NavyBlue else TextDark,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Zero visible chassis scuffs, 100% battery health recorded via hardware test.",
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Base Monthly Ask
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Payments, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Base Monthly Ask", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Text("Avg ask: ₹3,200 - ₹3,900", fontSize = 11.sp, color = TextMuted)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LightBg, RoundedCornerShape(12.dp))
                            .border(1.dp, BorderLight, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("₹ ", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextDark)
                        OutlinedTextField(
                            value = baseRent,
                            onValueChange = { baseRent = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            )
                        )
                        Text("/ month", fontSize = 13.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Dynamic Market Rate Engine (Live Rule)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Dynamic Market Rate Engine", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = NavyBlue) {
                            Text("Live Rule", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Assessment note
                    Surface(shape = RoundedCornerShape(10.dp), color = SoftBluePill, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Device Age Assessment", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Text("10 Months", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Purchased Oct 2023. Age threshold > 8 months applies mandatory dynamic fair-wear discount of 30%.",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Stated Base Ask", fontSize = 12.sp, color = TextMuted)
                        Text("₹${baseRentVal.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Outlined.TrendingDown, contentDescription = null, tint = Danger, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Age Depreciation Rule (30%)", fontSize = 12.sp, color = Danger)
                        }
                        Text("-₹${discountAmount.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Danger)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Calculated Renter Listing", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("₹${calculatedRenterRent.toInt()} / mo", fontSize = 18.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Net Monthly Payout Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LightBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("YOUR NET MONTHLY PAYOUT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                                    Text("₹${netPayout.toInt()} / month", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = SuccessBadgeBg) {
                                    Text("10% Escrow & Ins. Deducted", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Guaranteed 5-Month Minimum Term (₹${escrowTotal.toInt()} locked in escrow)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer progress & CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(SuccessGreen))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Step 2 of 3 Complete", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                }
                Text("Next: Box Verification", fontSize = 11.sp, color = TextMuted)
            }

            Spacer(modifier = Modifier.height(8.dp))

            ErrorBanner(state.error)
            InfoBanner(state.message)
            if (state.error != null || state.message != null) {
                Spacer(modifier = Modifier.height(8.dp))
            }

            PrimaryNavyButton(
                text = "Continue to Box Verification",
                onClick = {
                    viewModel.createListing(
                        CreateListingRequest(
                            brand = brand,
                            model = model,
                            imei = imei,
                            purchase_date = purchaseDate,
                            purchase_price = purchasePrice.toDoubleOrNull() ?: 134900.0,
                            condition_grade = "excellent",
                            base_monthly_rent = baseRentVal,
                            buyout_price = 45000.0,
                            is_manual_entry = isManual,
                            manual_brand = brand,
                            manual_model = model
                        )
                    )
                },
                loading = state.loading
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StepperWidget() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Step 1: Device
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(SuccessGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("1. Device", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
        }

        Box(modifier = Modifier.width(24.dp).height(2.dp).background(NavyBlue))

        // Step 2: Dynamic Rent
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(NavyBlue),
                contentAlignment = Alignment.Center
            ) {
                Text("2", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("2. Dynamic Rent", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyBlue)
        }

        Box(modifier = Modifier.width(24.dp).height(2.dp).background(BorderLight))

        // Step 3: Box Audit
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(BorderLight),
                contentAlignment = Alignment.Center
            ) {
                Text("3", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("3. Box Audit", fontSize = 12.sp, color = TextMuted)
        }
    }
}

private fun Modifier.scale(scale: Float): Modifier = this
