package com.phonerental.app.ui.screens.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.MyDeviceReturnDestinationDto
import com.phonerental.app.data.remote.dto.UpdateDeviceReturnAddressRequest
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.viewmodel.ContractViewModel
import com.phonerental.app.viewmodel.PaymentViewModel

data class LeasedDeviceDetailModel(
    val id: String,
    val contractCode: String = "",
    val brand: String,
    val model: String,
    val specs: String,
    val imei: String,
    val monthlyRent: Double,
    val elapsedMonths: Int,
    val totalMonths: Int = 5,
    val isCurrentMonthPaid: Boolean = false,
    val currentMonthPaidDate: String = "",
    val utrNumber: String = "",
    val bankAccount: String = "",
    val isManageActionOnly: Boolean = false,
    val endDate: String = "",
    val remainingMonthsCount: Int? = null,
    val earnedRentOverride: Double? = null,
    val remainingBalanceOverride: Double? = null,
    val daysRemainingInAgreement: Int? = null,
    val returnWindowOpen: Boolean = false,
    val returnDestination: MyDeviceReturnDestinationDto? = null
)

@Composable
fun PaymentHistoryScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: PaymentViewModel = hiltViewModel(),
    contractViewModel: ContractViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadHistory() }

    val contractState by contractViewModel.state.collectAsState()
    LaunchedEffect(Unit) { contractViewModel.loadContracts(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    var editingReturnDevice by remember { mutableStateOf<LeasedDeviceDetailModel?>(null) }

    LaunchedEffect(state.returnAddressMessage) {
        val msg = state.returnAddressMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearReturnAddressMessage()
        }
    }

    val totalReceived = remember(state.myDevices, state.payments) {
        if (state.myDevices.isNotEmpty()) {
            state.myDevices.sumOf { it.total_paid_so_far }
        } else {
            state.payments.filter { it.status == "paid" }.sumOf { it.amount }
        }
    }

    val remainingRent = remember(state.myDevices, state.payments) {
        if (state.myDevices.isNotEmpty()) {
            state.myDevices.sumOf { it.remaining_amount }
        } else {
            state.payments.filter { it.status == "pending" || it.status == "late" }.sumOf { it.amount }
        }
    }

    val monthlyIncome = remember(state.myDevices, state.payments) {
        if (state.myDevices.isNotEmpty()) {
            state.myDevices.sumOf { it.monthly_rent }
        } else {
            state.payments.sortedByDescending { it.due_date }.take(1).sumOf { it.amount }
        }
    }

    val contractsById = remember(contractState.contracts) {
        contractState.contracts.associateBy { it.id }
    }

    val displayDevices = remember(state.myDevices, state.payments, contractsById) {
        val fromCustody = state.myDevices.map { d ->
            val latestPaid = d.history.maxByOrNull { it.installment_no }
            LeasedDeviceDetailModel(
                id = d.id,
                contractCode = d.contract_code.orEmpty(),
                brand = d.brand?.takeIf { it.isNotBlank() } ?: "Smartphone",
                model = d.model?.trim().orEmpty(),
                specs = d.specs.orEmpty(),
                imei = d.imei.orEmpty(),
                monthlyRent = d.monthly_rent,
                elapsedMonths = d.paid_installments,
                totalMonths = d.contract_months.coerceAtLeast(1),
                isCurrentMonthPaid = d.paid_installments > 0,
                currentMonthPaidDate = latestPaid?.paid_date?.take(10).orEmpty(),
                utrNumber = latestPaid?.utr_number.orEmpty(),
                bankAccount = latestPaid?.upi_id.orEmpty(),
                isManageActionOnly = false,
                endDate = d.end_date.orEmpty(),
                remainingMonthsCount = d.remaining_installments,
                earnedRentOverride = d.total_paid_so_far,
                remainingBalanceOverride = d.remaining_amount,
                daysRemainingInAgreement = d.days_remaining_in_agreement,
                returnWindowOpen = d.return_window_open,
                returnDestination = d.return_destination
            )
        }

        val custodyIds = buildSet {
            state.myDevices.forEach { d ->
                add(d.id)
                if (!d.listing_id.isNullOrBlank()) add(d.listing_id)
                if (!d.contract_code.isNullOrBlank()) add(d.contract_code)
            }
        }

        val fromLegacyPayments = state.payments
            .groupBy { it.contract_id }
            .filterKeys { it !in custodyIds }
            .mapNotNull { (contractId, contractPayments) ->
                val firstPay = contractPayments.minByOrNull { it.due_date } ?: return@mapNotNull null
                val contract = contractsById[contractId]
                val paidCount = contractPayments.count { it.status == "paid" }

                LeasedDeviceDetailModel(
                    id = contractId,
                    brand = contract?.brand ?: "Smartphone",
                    model = contract?.model?.trim().orEmpty(),
                    specs = "",
                    imei = "",
                    monthlyRent = contract?.monthly_rent ?: firstPay.amount,
                    elapsedMonths = paidCount,
                    totalMonths = contract?.let {
                        (DateUtils.monthsBetween(it.start_date, it.lock_in_end_date)).coerceAtLeast(1)
                    } ?: 5,
                    isCurrentMonthPaid = contractPayments.any { it.status == "paid" && it.due_date == firstPay.due_date },
                    currentMonthPaidDate = firstPay.paid_at?.take(10).orEmpty(),
                    utrNumber = firstPay.gateway_payment_id.orEmpty(),
                    bankAccount = "",
                    isManageActionOnly = false
                )
            }

        fromCustody + fromLegacyPayments
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            // TopBar with Blue squircle logo + Mumbai + Center Device Pill + Share/Bell/Avatar
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Logo & Brand Name
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = "PhoneRent Logo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "PhoneRent",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    // Right: Notification Bell Icon with green unread dot
                    IconButton(
                        onClick = { onNavigate("notifications") },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(24.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            PhoneRentBottomNav(
                currentRoute = "payments",
                onNavigate = { route ->
                    when (route) {
                        "browse" -> onBack()
                        else -> onNavigate(route)
                    }
                }
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header: My Leased Devices + 2 Active Pill
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "My Leased Devices",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Track 5-month tenure, monthly rent, and payment status",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }

            // 2. Top Summary Ledger (Monthly Income & Remaining Rent)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: MONTHLY INCOME
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFDCFCE7)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Payments,
                                        contentDescription = null,
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "MONTHLY INCOME",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "₹${monthlyIncome.toInt()} / mo",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "₹${totalReceived.toInt()} total received",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF16A34A)
                            )
                        }
                    }

                    // Card 2: REMAINING RENT
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE0F2FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Article,
                                        contentDescription = null,
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "REMAINING RENT",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "₹${remainingRent.toInt()}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "5-Mo balance left",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }

            // 3. Leased Devices List
            items(displayDevices, key = { it.id }) { device ->
                LeasedDeviceCard(
                    device = device,
                    onClick = { onNavigate("contract_detail/${device.id}") },
                    onEditReturnAddress = { editingReturnDevice = device }
                )
            }

            // 4. 100% Escrow Protection Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0F9FF),
                    border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "100% Escrow Protection",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "All hardware collateral insured by PhoneRent Guarantee Fund.",
                                fontSize = 11.5.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }
            }
        }
    }

    editingReturnDevice?.let { targetDevice ->
        EditReturnAddressDialog(
            device = targetDevice,
            saving = state.updatingReturnAddress,
            onDismiss = {
                if (!state.updatingReturnAddress) editingReturnDevice = null
            },
            onSave = { request ->
                viewModel.updateDeviceReturnAddress(
                    deviceId = targetDevice.id,
                    request = request,
                    onSuccess = {
                        editingReturnDevice = null
                    }
                )
            }
        )
    }
}

@Composable
private fun LeasedDeviceCard(
    device: LeasedDeviceDetailModel,
    onClick: () -> Unit,
    onEditReturnAddress: () -> Unit
) {
    val remainingMonths = device.remainingMonthsCount ?: (device.totalMonths - device.elapsedMonths).coerceAtLeast(0)
    val earnedRent = (device.earnedRentOverride ?: (device.monthlyRent * device.elapsedMonths)).toInt()
    val remainingBalance = (device.remainingBalanceOverride ?: (device.monthlyRent * remainingMonths)).toInt()
    val progressFraction = (device.elapsedMonths / device.totalMonths.toFloat()).coerceIn(0.15f, 1.0f)

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row: Phone icon + Title + Specs + Green indicator bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F5F9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Smartphone,
                            contentDescription = null,
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "${device.brand} ${device.model}",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (device.specs.isNotBlank()) {
                            Text(
                                device.specs,
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        Text(
                            if (device.imei.isBlank()) {
                                "Contract #${device.contractCode.ifBlank { device.id }}"
                            } else {
                                "IMEI: **** ${device.imei.takeLast(6)} • ${device.contractCode.ifBlank { "#${device.id}" }}"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF0284C7)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (device.returnWindowOpen) Color(0xFFF59E0B) else Color(0xFF86EFAC)
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tenure Progress Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tenure: Month ${device.elapsedMonths} of ${device.totalMonths} Completed",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0F172A)
                )
                val daysLeftText = device.daysRemainingInAgreement?.let { d ->
                    when {
                        d < 0 -> "Agreement Ended (${-d}d ago)"
                        d == 0 -> "Ends Today (0 Days Left)"
                        else -> "$remainingMonths Mo (${d} Days Left)"
                    }
                } ?: "$remainingMonths Months (${remainingMonths * 30} Days) Remaining"
                Text(
                    text = daysLeftText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (device.returnWindowOpen) Color(0xFFB45309) else Color(0xFF0284C7)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (device.returnWindowOpen) Color(0xFFF59E0B) else Color(0xFF0284C7),
                trackColor = Color(0xFFE2E8F0)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Rent Paid / Custody Status Banner
            val bannerBg = if (device.elapsedMonths > 0) Color(0xFFECFDF5) else Color(0xFFEFF6FF)
            val bannerBorder = if (device.elapsedMonths > 0) Color(0xFFA7F3D0) else Color(0xFFBFDBFE)
            val badgeColor = if (device.elapsedMonths > 0) Color(0xFF059669) else Color(0xFF2563EB)
            val titleColor = if (device.elapsedMonths > 0) Color(0xFF065F46) else Color(0xFF1E3A8A)
            val subColor = if (device.elapsedMonths > 0) Color(0xFF047857) else Color(0xFF1D4ED8)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bannerBg,
                border = BorderStroke(1.dp, bannerBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(badgeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (device.elapsedMonths > 0) Icons.Outlined.Check else Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (device.elapsedMonths > 0) "THIS MONTH RENT: PAID & CREDITED" else "VERIFIED IN CUSTODY • RENT ACTIVE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Text(
                            text = if (device.elapsedMonths > 0) {
                                buildString {
                                    append("Credited")
                                    if (device.currentMonthPaidDate.isNotBlank()) append(" on ${device.currentMonthPaidDate}")
                                    if (device.utrNumber.isNotBlank()) append(" • UTR #${device.utrNumber}")
                                }
                            } else {
                                "Monthly payouts scheduled to your linked UPI account"
                            },
                            fontSize = 11.sp,
                            color = subColor
                        )
                    }
                }
            }

            // 4-Day Return Delivery Address Window (shows exactly 4 days before return date)
            val returnDest = device.returnDestination
            if (device.returnWindowOpen && returnDest != null) {
                Spacer(modifier = Modifier.height(12.dp))
                val isBookedOrDone = returnDest.return_status == "booked" || returnDest.return_status == "delivered"
                val retCardBg = if (isBookedOrDone) Color(0xFFF0FDF4) else Color(0xFFFFFBEB)
                val retCardBorder = if (isBookedOrDone) Color(0xFF86EFAC) else Color(0xFFFDE68A)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = retCardBg,
                    border = BorderStroke(1.dp, retCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.LocalShipping,
                                    contentDescription = null,
                                    tint = if (isBookedOrDone) Color(0xFF15803D) else Color(0xFFB45309),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Return Delivery Address",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (returnDest.is_custom_updated) Color(0xFFDBEAFE) else Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = when (returnDest.return_status) {
                                        "delivered" -> "Returned"
                                        "booked" -> "Courier Booked"
                                        else -> if (returnDest.is_custom_updated) "Custom Address" else "Original Address"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (returnDest.is_custom_updated) Color(0xFF1E40AF) else Color(0xFF92400E),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (!returnDest.recipient.isNullOrBlank()) {
                            Text(
                                text = listOfNotNull(
                                    returnDest.recipient.takeIf { it.isNotBlank() },
                                    returnDest.phone?.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0F172A)
                            )
                        }
                        Text(
                            text = returnDest.formatted_address?.takeIf { it.isNotBlank() }
                                ?: "Original pickup address on file",
                            fontSize = 11.5.sp,
                            color = Color(0xFF334155),
                            lineHeight = 16.sp
                        )

                        if (!returnDest.return_waybill.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Return Tracking AWB: ${returnDest.return_waybill}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = when {
                                returnDest.return_status == "delivered" ->
                                    "Your phone has been returned to this address."
                                returnDest.return_status == "booked" ->
                                    "Return dispatch booked with this address. Contact support for urgent changes."
                                returnDest.is_custom_updated ->
                                    "Updated address synced with PhoneRent Admin. You can modify it before dispatch."
                                else ->
                                    "Phone return due soon. If you don't set a new address, it will return to this original pickup address."
                            },
                            fontSize = 10.5.sp,
                            color = Color(0xFF64748B),
                            lineHeight = 14.sp
                        )

                        if (returnDest.can_edit) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onEditReturnAddress,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFF0F172A)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (returnDest.is_custom_updated) "Change Return Address" else "Change Return Address (Optional)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }
                        }
                    }
                }
            } else if (device.daysRemainingInAgreement != null && device.endDate.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Return address unlocks 4 days before ${device.endDate.take(10)}",
                        fontSize = 10.5.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!device.isManageActionOnly) {
                // 3-Column Financial Breakdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("MONTHLY RENT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("₹${device.monthlyRent.toInt()}/mo", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text("Guaranteed", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF16A34A))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("TOTAL RECEIVED", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("₹$earnedRent", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                            Text("${device.elapsedMonths} mos credited", fontSize = 9.5.sp, color = Color(0xFF64748B))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("REMAINING BAL.", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("₹$remainingBalance", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0284C7))
                            Text("$remainingMonths mos left", fontSize = 9.5.sp, color = Color(0xFF64748B))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Footer Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (device.bankAccount.isBlank()) "Transferred to your linked account"
                            else "Transferred to ${device.bankAccount.take(17)}...",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Agreement & Receipts",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0284C7)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            } else {
                // Action Row for iPhone 15: Guaranteed Payout + Manage Device button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Guaranteed Payout",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            "₹${device.monthlyRent.toInt()} / mo",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "Manage Device >",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditReturnAddressDialog(
    device: LeasedDeviceDetailModel,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (UpdateDeviceReturnAddressRequest) -> Unit
) {
    val dest = device.returnDestination
    var recipient by remember(device.id) { mutableStateOf(dest?.recipient.orEmpty()) }
    var phone by remember(device.id) { mutableStateOf(dest?.phone.orEmpty()) }
    var address by remember(device.id) { mutableStateOf(dest?.address.orEmpty()) }
    var landmark by remember(device.id) { mutableStateOf(dest?.landmark.orEmpty()) }
    var city by remember(device.id) { mutableStateOf(dest?.city.orEmpty()) }
    var state by remember(device.id) { mutableStateOf(dest?.state?.ifBlank { "Maharashtra" } ?: "Maharashtra") }
    var pincode by remember(device.id) { mutableStateOf(dest?.pincode.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Change Return Delivery Address",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${device.brand} ${device.model} • Updates Admin Return Queue live",
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!dest?.origin_formatted_address.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "ORIGINAL PICKUP ADDRESS (DEFAULT)",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dest?.origin_formatted_address.orEmpty(),
                                fontSize = 11.sp,
                                color = Color(0xFF334155)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("10-Digit Mobile Number *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Flat / Building / Street Address *") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text("Landmark (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pincode,
                        onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Pincode *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f)
                    )
                }
                OutlinedTextField(
                    value = state,
                    onValueChange = { state = it },
                    label = { Text("State") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError!!,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFDC2626)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    val cleanPhone = phone.trim()
                    val cleanAddr = address.trim()
                    val cleanPin = pincode.trim()
                    val cleanCity = city.trim()
                    when {
                        cleanPhone.length != 10 ->
                            validationError = "Enter a valid 10-digit mobile number."
                        cleanAddr.length < 5 ->
                            validationError = "Enter complete street address (at least 5 characters)."
                        cleanCity.isBlank() ->
                            validationError = "Enter city name."
                        cleanPin.length != 6 ->
                            validationError = "Enter a valid 6-digit pincode."
                        else -> {
                            validationError = null
                            onSave(
                                UpdateDeviceReturnAddressRequest(
                                    recipient = recipient.trim(),
                                    phone = cleanPhone,
                                    address = cleanAddr,
                                    landmark = landmark.trim(),
                                    city = cleanCity,
                                    state = state.trim().ifBlank { "Maharashtra" },
                                    pincode = cleanPin
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A))
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text("Save Return Address")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("Cancel")
            }
        }
    )
}
