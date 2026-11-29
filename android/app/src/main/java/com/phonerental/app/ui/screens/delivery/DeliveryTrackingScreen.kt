package com.phonerental.app.ui.screens.delivery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.AppCard
import com.phonerental.app.ui.components.GradientHeroCard
import com.phonerental.app.ui.components.SkeletonCard
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.DeliveryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryTrackingScreen(
    waybillNumber: String? = null,
    phoneModel: String = "",
    deliveryPincode: String = "",
    customerUniqueId: String? = null,
    onBack: () -> Unit = {},
    deliveryViewModel: DeliveryViewModel = hiltViewModel()
) {
    val state by deliveryViewModel.state.collectAsState()
    val waybill = waybillNumber?.takeIf { it.isNotBlank() }

    LaunchedEffect(waybill) {
        deliveryViewModel.track(waybill.orEmpty())
        if (waybill != null) {
            // Keep the timeline live while the user is watching this screen.
            while (true) {
                kotlinx.coroutines.delay(30_000)
                deliveryViewModel.track(waybill, silent = true)
            }
        }
    }

    var checkPincodeText by remember { mutableStateOf(deliveryPincode.filter { it.isDigit() }.take(6)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Delivery Tracking", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text(
                            waybill ?: "No shipment dispatched",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { deliveryViewModel.track(waybill.orEmpty(), silent = state.track != null) }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh tracking status", tint = TextDark)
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                state.loading -> ShipmentSkeleton()

                waybill == null -> EmptyShipmentCard(
                    title = "No shipment dispatched yet",
                    body = "A tracking number appears here once a return pickup or delivery is booked for this lease."
                )

                state.error != null -> EmptyShipmentCard(
                    title = "Tracking unavailable",
                    body = state.error!!,
                    actionLabel = "Retry",
                    onAction = { deliveryViewModel.track(waybill.orEmpty()) }
                )

                else -> {
                    val track = state.track

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(SuccessGreen))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Live tracking • refreshes every 30s",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )
                    }

                    DeliveryRouteMapCard(
                        waybill = waybill,
                        status = track?.currentStatus,
                        eta = track?.expectedDelivery,
                        courier = track?.courier
                    )

                    // 1. Current status card
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(AppRadius.md),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = AppElevation.level1,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            // Customer Unique ID displayed prominently for admin reference
                            if (!customerUniqueId.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Customer ID", fontSize = 11.sp, color = TextMuted)
                                        Text(customerUniqueId!!, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NavyBlue)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = BorderLight)
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("AWB / Waybill Number", fontSize = 11.sp, color = TextMuted)
                                    Text(waybill, fontSize = 16.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                                }
                                Surface(shape = RoundedCornerShape(20.dp), color = SoftBluePill) {
                                    Text(
                                        track?.currentStatus?.ifBlank { "PROCESSING" } ?: "PROCESSING",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SoftBlueText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = BorderLight)
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE0F2FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Expected Delivery", fontSize = 12.sp, color = TextMuted)
                                    Text(
                                        track?.expectedDelivery ?: "Awaiting carrier scan",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    if (phoneModel.isNotBlank()) {
                                        Text("Device: $phoneModel", fontSize = 12.sp, color = TextMuted)
                                    }
                                }
                            }

                            val description = track?.statusDescription
                            if (!description.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(description, fontSize = 12.sp, color = TextDark, lineHeight = 16.sp)
                            }
                            val courier = track?.courier
                            if (!courier.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Carrier: $courier", fontSize = 11.sp, color = TextMuted)
                            }
                        }
                    }

                    // 2. Carrier timeline (only real scans)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(AppRadius.md),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Shipment Journey", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.height(14.dp))

                            val steps = track?.timeline.orEmpty()
                            if (steps.isEmpty()) {
                                Text(
                                    "The carrier has not scanned this parcel yet. Updates will appear here automatically.",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    lineHeight = 16.sp
                                )
                            } else {
                                steps.forEachIndexed { index, step ->
                                    val isCurrent = step.done && index == steps.indexOfLast { it.done }
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isCurrent) 24.dp else 20.dp)
                                                    .clip(CircleShape)
                                                    .background(if (step.done) SuccessGreen else BorderLight),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (step.done) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(12.dp))
                                                }
                                            }
                                            if (index < steps.size - 1) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(3.dp)
                                                        .height(40.dp)
                                                        .background(if (step.done) SuccessGreen else BorderLight)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.padding(bottom = if (index < steps.size - 1) 18.dp else 0.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    step.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (step.done) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (step.done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (isCurrent) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Surface(shape = RoundedCornerShape(AppRadius.pill), color = SuccessBadgeBg) {
                                                        Text(
                                                            "CURRENT",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = DarkGreenText,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (!step.time.isNullOrBlank()) {
                                                Text(
                                                    step.time,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Real pincode serviceability check
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(AppRadius.md),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PinDrop, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check Delivery / Reverse Pickup PIN", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = checkPincodeText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }
                                if (digits.length <= 6) checkPincodeText = digits
                            },
                            placeholder = { Text("Enter 6-digit PIN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (checkPincodeText.length == 6 && !checkPincodeText.startsWith("0")) {
                                    deliveryViewModel.checkServiceability(checkPincodeText)
                                }
                            },
                            enabled = !state.checking && checkPincodeText.length == 6,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
                        ) {
                            if (state.checking) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = SurfaceWhite, strokeWidth = 2.dp)
                            } else {
                                Text("Verify", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val svc = state.serviceability
                    val svcError = state.serviceabilityError
                    when {
                        svcError != null -> Text(svcError, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Danger)
                        svc != null && svc.isServiceable == true -> Text(
                            "Serviceable — ${svc.courierPartner ?: "express courier"}" +
                                (svc.estimatedDays?.let { " • ~$it day(s)" } ?: ""),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkGreenText
                        )
                        svc != null && svc.isServiceable == false -> Text(
                            "Not serviceable for doorstep delivery at $checkPincodeText",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Danger
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShipmentSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        SkeletonCard()
        SkeletonCard()
    }
}

@Composable
private fun DeliveryRouteMapCard(
    waybill: String?,
    status: String?,
    eta: String?,
    courier: String?
) {
    GradientHeroCard(
        gradient = HeroGradient,
        contentPadding = PaddingValues(AppSpacing.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    "LIVE SHIPMENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = SurfaceWhite.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    waybill ?: "Awaiting waybill",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite
                )
            }
            Surface(
                shape = RoundedCornerShape(AppRadius.pill),
                color = SurfaceWhite.copy(alpha = 0.14f)
            ) {
                Text(
                    status?.ifBlank { "PROCESSING" } ?: "PROCESSING",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(AppSpacing.xl))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(SuccessGradientEnd)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(SurfaceWhite.copy(alpha = 0.35f))
            )
            Icon(
                Icons.Default.LocalShipping,
                contentDescription = null,
                tint = SurfaceWhite,
                modifier = Modifier.size(22.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(SurfaceWhite.copy(alpha = 0.35f))
            )
            Icon(
                Icons.Default.LocationOn,
                contentDescription = null,
                tint = SuccessGradientEnd,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                courier?.let { "Carrier: $it" } ?: "Carrier assigned at pickup",
                style = MaterialTheme.typography.bodySmall,
                color = SurfaceWhite.copy(alpha = 0.75f)
            )
            Text(
                eta ?: "ETA pending",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = SurfaceWhite
            )
        }
    }
}

@Composable
private fun EmptyShipmentCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            Text(body, fontSize = 12.sp, color = TextMuted, lineHeight = 17.sp)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(actionLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
