package com.phonerental.app.ui.screens.contract

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.R
import com.phonerental.app.data.remote.dto.ContractDeliveryDto
import com.phonerental.app.data.remote.dto.ContractPdfResponse
import com.phonerental.app.data.remote.dto.DeliveryAddressDto
import com.phonerental.app.data.remote.dto.isRentPayable
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.navigation.Routes
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.util.CashfreeHelper
import com.phonerental.app.util.RazorpayHelper
import com.phonerental.app.viewmodel.AuthViewModel
import com.phonerental.app.viewmodel.ContractViewModel
import com.phonerental.app.viewmodel.PaymentViewModel
import com.phonerental.app.viewmodel.ContractActionsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractDetailScreen(
    contractId: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    contractViewModel: ContractViewModel = hiltViewModel(),
    paymentViewModel: PaymentViewModel = hiltViewModel(),
    contractActionsViewModel: ContractActionsViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by contractViewModel.state.collectAsState()
    val paymentState by paymentViewModel.state.collectAsState()
    val actionState by contractActionsViewModel.state.collectAsState()
    val session by authViewModel.session.collectAsState()

    LaunchedEffect(contractId) {
        contractViewModel.loadContract(contractId)
        paymentViewModel.loadContractPayments(contractId)
        contractActionsViewModel.loadDelivery(contractId)
    }

    LaunchedEffect(actionState.message) {
        if (!actionState.message.isNullOrBlank()) {
            contractViewModel.loadContract(contractId)
        }
    }

val contract = state.contract
    val activeContract = contract?.takeIf { it.id == contractId }
    var paymentFeedback by remember { mutableStateOf<String?>(null) }
    var paymentError by remember { mutableStateOf<String?>(null) }
    var showRecallDialog by remember { mutableStateOf(false) }
    var showSellDialog by remember { mutableStateOf(false) }
    var showEditDeliveryDialog by remember { mutableStateOf(false) }
    var showCancelDeliveryDialog by remember { mutableStateOf(false) }
    var pdfDownloadResult by remember { mutableStateOf<ContractPdfResponse?>(null) }
    var pdfDownloading by remember { mutableStateOf(false) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    val phoneModel = activeContract
        ?.let { listOfNotNull(it.brand, it.model).joinToString(" ").trim().ifBlank { "Phone" } }
        ?: "Phone"
    val monthlyRent = activeContract?.monthly_rent ?: 0.0
    val baseRent = activeContract?.let { it.monthly_rent / 0.70 } ?: 0.0

    val contractPayments = paymentState.contractPayments
    val duePayment = contractPayments.firstOrNull { it.isRentPayable() }
    val paidInstallments = contractPayments.count { it.status == "paid" }
    val isRenter = session?.userId != null && session?.userId == activeContract?.renter_id
    val canPay = activeContract?.status == "active" && isRenter
    val payableAmount = duePayment?.let { it.amount + it.late_fee } ?: monthlyRent

    val startRentPayment: (Double, String) -> Unit = { amountToPay, transactionId ->
        paymentError = null
        paymentFeedback = null
        paymentViewModel.initiateCashfree(contractId, amountToPay, transactionId) { orderRes ->
            CashfreeHelper.openCheckout(
                context = context,
                orderId = orderRes.order_id,
                paymentSessionId = orderRes.payment_session_id,
                paymentUrl = orderRes.payment_url,
                amountInRupees = amountToPay,
                userName = session?.fullName.orEmpty(),
                userEmail = session?.email.orEmpty(),
                userPhone = "",
                onSuccess = { paymentId ->
                    paymentViewModel.verify(
                        orderId = orderRes.order_id,
                        paymentId = paymentId,
                        signature = "cf_verified",
                        transactionId = transactionId
                    ) { result ->
                        if (result.success) {
                            paymentFeedback = "Monthly rent paid successfully via Cashfree."
                            contractViewModel.loadContract(contractId)
                            paymentViewModel.loadContractPayments(contractId)
                        } else {
                            paymentError = result.error ?: "Payment verification failed."
                        }
                    }
                },
                onError = { errMsg -> paymentError = errMsg }
            )
        }
    }

    // Never render placeholder contract data: wait for the real lease to load.
    if (activeContract == null) {
        val stillLoading = state.loading || state.loadedContractId != contractId
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Lease Details", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
                )
            },
            containerColor = LightBg
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (stillLoading) {
                    CircularProgressIndicator(color = NavyBlue, strokeWidth = 3.dp)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Lease not available", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            state.error ?: "We couldn't load this lease. Check your connection and try again.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onBack,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite)
                        ) {
                            Text("Go Back", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            PhoneRentTopBar(
                location = "Mumbai, IN",
                onNotificationClick = { onNavigate("notifications") },
                onProfileClick = { onNavigate("profile") },
                showProfile = false
            )
        },
        bottomBar = {
            PhoneRentBottomNav(
                currentRoute = "my_contracts",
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
            // Header: Lease Agreement & Contract Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "LEASE AGREEMENT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlue,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        "Contract #PR-88219",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = TextDark
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SurfaceWhite)
                        .border(1.dp, BorderLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = "Menu", tint = TextDark)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Status Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(SuccessGreen))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Active • On Track", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Secured by Escrow", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Device Info Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(DemoCatalog.getServerImageUrl(phoneModel))
                                        .crossfade(true)
                                        .placeholder(R.drawable.phone_placeholder)
                                        .error(R.drawable.phone_placeholder)
                                        .build(),
                                    contentDescription = phoneModel,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(phoneModel, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Obsidian • 128 GB • Physical SIM + eSIM", fontSize = 11.sp, color = TextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("IMEI: **** 4092", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("• Pristine Condition", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Lender Info Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SoftBluePill),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("RD", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SoftBlueText)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Rohan D.", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(12.dp))
                                }
                                Text("Doorstep Handover Complete", fontSize = 11.sp, color = TextMuted)
                            }
                        }

                        OutlinedButton(
                            onClick = { onNavigate("chat_contract/$contractId") },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp),
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = TextDark, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Contract Actions
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("CONTRACT ACTIONS", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Device Insurance", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                            Text(
                                if (contract?.insurance_covered == true) "Cover active" else "Add accidental damage cover",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = contract?.insurance_covered == true,
                            onCheckedChange = { contractActionsViewModel.toggleInsurance(contractId, it) },
                            enabled = !actionState.loading
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { contractActionsViewModel.extend(contractId, 1) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !actionState.loading
                        ) { Text("Extend +1 mo", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        OutlinedButton(
                            onClick = { contractActionsViewModel.earlyReturn(contractId) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !actionState.loading
                        ) { Text("Return early", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(Routes.handoff(contractId, "checkout", contract?.handoff_token)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = true
                        ) { Text("Handover code", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        OutlinedButton(
                            onClick = { onNavigate(Routes.handoff(contractId, "checkin", contract?.handoff_token)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = true
                        ) { Text("Return device", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(Routes.rateContract(contractId)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = true
                        ) { Text("Rate rental", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        OutlinedButton(
                            onClick = { onNavigate(Routes.disputeContract(contractId)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = true
                        ) { Text("Raise dispute", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            val awb = "SRK" + contractId.takeLast(8).uppercase()
                            onNavigate(Routes.deliveryTracking(waybill = awb, model = phoneModel))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Track Doorstep Delivery (Shiprocket)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    ErrorBanner(actionState.error) { contractActionsViewModel.clearError() }
                    InfoBanner(actionState.message)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Doorstep Delivery (Shiprocket) Card
            val delivery = actionState.delivery
            if (delivery != null && delivery.status != "not_requested") {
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
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Doorstep Delivery", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            val status = delivery.status.orEmpty()
                            val chipColor = when (status) {
                                "booked", "delivered" -> SuccessGreen
                                "cancelled" -> Danger
                                "booking_failed", "failed" -> Danger
                                else -> Warning
                            }
                            val chipLabel = when (status) {
                                "booked" -> "Pickup booked"
                                "delivered" -> "Delivered"
                                "cancelled" -> "Cancelled"
                                "booking_failed", "failed" -> "Retrying"
                                "awaiting_address" -> "Address needed"
                                "pending" -> "Processing"
                                else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = chipColor.copy(alpha = 0.12f)) {
                                Text(
                                    chipLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = chipColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val addressLine = listOfNotNull(
                            delivery.address,
                            delivery.landmark,
                            listOfNotNull(delivery.city, delivery.state).joinToString(", ").ifBlank { null },
                            delivery.pincode
                        ).joinToString(" • ")
                        if (addressLine.isNotBlank()) {
                            Text(
                                if (delivery.direction == "forward") "Deliver to" else "Pick up from",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                listOfNotNull(delivery.recipient, delivery.phone).joinToString(" · ").ifBlank { "Receiver" },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            Text(addressLine, fontSize = 11.sp, color = TextMuted, lineHeight = 15.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (!delivery.waybill.isNullOrBlank()) {
                            Text("AWB: ${delivery.waybill}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Spacer(modifier = Modifier.height(6.dp))
                        } else if (delivery.status == "booking_failed" || delivery.status == "failed") {
                            Text(
                                "The courier partner is temporarily unavailable. We retry automatically — you can also re-attempt by saving your address again.",
                                fontSize = 10.5.sp,
                                color = TextMuted,
                                lineHeight = 14.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (delivery.cancel_reason != null && delivery.status == "cancelled") {
                            Text("Reason: ${delivery.cancel_reason}", fontSize = 10.5.sp, color = Danger)
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        val canEdit = delivery.editable && delivery.status != "not_requested"
                        if (canEdit) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showEditDeliveryDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !actionState.deliveryLoading
                                ) { Text("Edit address", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                                OutlinedButton(
                                    onClick = { showCancelDeliveryDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !actionState.deliveryLoading,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger)
                                ) { Text("Cancel delivery", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            if (showEditDeliveryDialog) {
                EditDeliveryDialog(
                    initial = delivery,
                    saving = actionState.deliveryLoading,
                    error = actionState.error,
                    onDismiss = { showEditDeliveryDialog = false; contractActionsViewModel.clearError() },
                    onSave = { address ->
                        contractActionsViewModel.updateDelivery(contractId, address)
                        showEditDeliveryDialog = false
                    }
                )
            }

            if (showCancelDeliveryDialog) {
                AlertDialog(
                    onDismissRequest = { showCancelDeliveryDialog = false },
                    icon = { Icon(Icons.Default.Cancel, contentDescription = null, tint = Danger) },
                    title = { Text("Cancel this delivery?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark) },
                    text = {
                        Text(
                            "The courier pickup will be cancelled. If the lease has not been accepted yet, your rental request will also be withdrawn.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                contractActionsViewModel.cancelDelivery(contractId, "Cancelled by customer")
                                showCancelDeliveryDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Danger)
                        ) { Text("Cancel delivery", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { showCancelDeliveryDialog = false }) {
                            Text("Keep it", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Lock-in Progress Card (40% Done)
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
                        Column {
                            Text("Lock-in Progress", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("5-Month Minimum Commitment", fontSize = 11.sp, color = TextMuted)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                            Text("40% Done", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 5-Month Timeline
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // M1: Paid
                        TimelineNode(label = "M1", subtext = "Paid", status = NodeStatus.PAID)
                        TimelineConnector(isCompleted = true)
                        // M2: Due
                        TimelineNode(label = "M2", subtext = "Due", status = NodeStatus.CURRENT)
                        TimelineConnector(isCompleted = false)
                        // M3: Dec
                        TimelineNode(label = "M3", subtext = "Dec", status = NodeStatus.FUTURE)
                        TimelineConnector(isCompleted = false)
                        // M4: Jan
                        TimelineNode(label = "M4", subtext = "Jan", status = NodeStatus.FUTURE)
                        TimelineConnector(isCompleted = false)
                        // M5: Buyout
                        TimelineNode(label = "M5", subtext = "Buyout", status = NodeStatus.FUTURE, isFinal = true)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PieChart, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Month 2 of 5 Active • 89 Days remaining in minimum lock-in",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Post Lock-in Device Return / Recall Card for Lender
            val fallbackRemainingMonths = DateUtils
                .monthsBetween(DateUtils.todayApi(), activeContract.lock_in_end_date)
                .coerceAtLeast(0)
            val lockInElapsed = state.eligibility?.lockInElapsed ?: (fallbackRemainingMonths == 0)
            val remainingMonths = state.eligibility?.remainingMonths ?: fallbackRemainingMonths

            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (lockInElapsed) NavyBlue else BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (lockInElapsed) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (lockInElapsed) SuccessGreen else AlertDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (lockInElapsed) "5-Month Lock-in Completed!" else "5-Month Lock-in Active",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (lockInElapsed) SuccessBadgeBg else AlertLight
                        ) {
                            Text(
                                if (lockInElapsed) "RECALL ELIGIBLE" else "$remainingMonths MO REMAINING",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lockInElapsed) DarkGreenText else AlertDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        if (lockInElapsed) {
                            "Your 5-month minimum lock-in period is complete! You can recall your phone anytime for Shiprocket doorstep return delivery."
                        } else {
                            "The 5-month minimum lock-in period is active. Device recall button enables automatically once 5 months complete."
                        },
                        fontSize = 11.sp,
                        color = TextMuted,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showRecallDialog = true },
                            enabled = lockInElapsed && !state.loading,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyBlue,
                                disabledContainerColor = LightBg,
                                disabledContentColor = TextMuted
                            )
                        ) {
                            Icon(Icons.Outlined.AssignmentReturn, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (lockInElapsed) "Recall Phone" else "🔒 Lock-In Active",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { showSellDialog = true },
                            enabled = lockInElapsed && !state.loading,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandBlue,
                                disabledContainerColor = LightBg,
                                disabledContentColor = TextMuted
                            )
                        ) {
                            Icon(Icons.Outlined.Sell, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (lockInElapsed) "Sell to Owner" else "🔒 Sell Locked",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Upcoming Payment Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Due Date Header
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (duePayment == null) SuccessBadgeBg else AlertLight,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = if (duePayment == null) SuccessGreen else AlertDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (duePayment == null) "No rent due right now"
                                    else "Due ${DateUtils.toDisplay(duePayment.due_date)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (duePayment == null) DarkGreenText else AlertDark
                                )
                            }
                            Surface(shape = RoundedCornerShape(4.dp), color = SurfaceWhite) {
                                Text(
                                    when {
                                        duePayment == null -> "SETTLED"
                                        duePayment.status == "late" -> "OVERDUE"
                                        else -> "PAY NOW"
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (duePayment == null) SuccessGreen else AlertDark,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Monthly Rental Amount", fontSize = 12.sp, color = TextMuted)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Base: ₹${baseRent.toInt()}", fontSize = 11.sp, color = TextMuted)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("[30% Age Discount applied]", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text("₹${monthlyRent.toInt()}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextDark)
                                Text("/month", fontSize = 11.sp, color = TextMuted)
                            }
                            Text("₹${baseRent.toInt()}", fontSize = 11.sp, color = TextSubtle, textDecoration = TextDecoration.LineThrough)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // RBI-Regulated Escrow Safeguard box
                    Surface(shape = RoundedCornerShape(10.dp), color = SoftBluePill, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RBI-Regulated Escrow Safeguard", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Funds are locked in high-grade custodial escrow and solely disbursed to the lender upon smooth continued usage verification.",
                                fontSize = 10.sp,
                                color = TextMuted,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Grace period: 3 calendar days. A 5% late penalty applies thereafter to guarantee device network safety.",
                            fontSize = 10.sp,
                            color = TextMuted,
                            lineHeight = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    ErrorBanner(paymentError ?: paymentState.error)
                    InfoBanner(paymentFeedback, color = SuccessGreen)
                    if (paymentError != null || paymentState.error != null || paymentFeedback != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Pay Rent Button via Cashfree
                    PrimaryNavyButton(
                        text = when {
                            !canPay -> "Rent is paid by the renter"
                            duePayment == null -> "No Rent Due"
                            else -> "Pay ₹${payableAmount.toInt()} Rent via Cashfree / UPI"
                        },
                        onClick = {
                            paymentError = null
                            paymentFeedback = null
                            when {
                                !canPay -> paymentError = "Only the renter can pay the monthly rent for this contract."
                                duePayment == null -> paymentError = "No monthly rent installment is due right now."
                                else -> startRentPayment(payableAmount, duePayment.id)
                            }
                        },
                        enabled = canPay && duePayment != null,
                        loading = paymentState.loading || paymentState.verifying
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Text("✓ Cashfree Verified", fontSize = 10.sp, color = TextMuted)
                        Text("✓ UPI AutoPay / Instant", fontSize = 10.sp, color = TextMuted)
                        Text("✓ 256-Bit TLS", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Payment History
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PAYMENT HISTORY", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text("$paidInstallments Completed", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (contractPayments.isEmpty()) {
                        Text(
                            "No rent payments recorded yet. Installments will appear here once the contract is active.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                    } else {
                        contractPayments.take(4).forEachIndexed { index, payment ->
                            if (index > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = BorderLight, thickness = 1.dp)
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            val total = payment.amount + payment.late_fee
                            HistoryItem(
                                title = if (payment.isRentPayable()) "Monthly Rent Installment" else "Monthly Rent Paid",
                                amount = "₹${total.toInt()}",
                                subtitle = if (payment.late_fee > 0) {
                                    "Includes late fee ₹${payment.late_fee.toInt()}"
                                } else {
                                    "Contract payment held in escrow"
                                },
                                paidDate = if (payment.paid_at != null) {
                                    "Paid on ${DateUtils.toDisplay(payment.paid_at)}"
                                } else {
                                    "Due ${DateUtils.toDisplay(payment.due_date)}"
                                },
                                isPaid = !payment.isRentPayable(),
                                actionLabel = if (payment.isRentPayable()) "Pay now" else "Receipt",
                                actionIcon = if (payment.isRentPayable()) Icons.Outlined.Payment else Icons.Outlined.Receipt,
                                onAction = if (payment.isRentPayable() && canPay) {
                                    { startRentPayment(total, payment.id) }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

// Legal & Documents Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                pdfDownloading = true
                                pdfError = null
                                pdfDownloadResult = null
                                coroutineScope.launch {
                                    val pdf = contractViewModel.downloadContractPdf(contractId)
                                    pdfDownloading = false
                                    if (pdf != null) {
                                        pdfDownloadResult = pdf
                                        pdf.agreement_url?.let { url ->
                                            // Open the PDF URL in browser
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            context.startActivity(intent)
                                        }
                                    }
                                }
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Signed Agreement", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text(
                                if (pdfDownloading) "Downloading..." else "PDF • 1.4 MB",
                                fontSize = 10.sp,
                                color = if (pdfDownloading) TextMuted else TextMuted
                            )
                        }
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Device Insurance", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Active Policy", fontSize = 10.sp, color = SuccessGreen)
                        }
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        if (showRecallDialog) {
            AlertDialog(
                onDismissRequest = { showRecallDialog = false },
                title = {
                    Column {
                        Text("Confirm Device Return Recall", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("5-Month Lock-In Period Completed ✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Shiprocket reverse pickup courier will be dispatched to pick up your $phoneModel and return it to your doorstep.",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LightBg,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("RETURN DESTINATION ADDRESS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                                Text("Lender Registered Address • Mumbai Hub", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Text("Doorstep Handover OTP Required on Delivery", fontSize = 10.sp, color = BrandBlue)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showRecallDialog = false
                            contractViewModel.requestBack(contractId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Confirm Recall & Book Courier", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRecallDialog = false }) {
                        Text("Cancel", color = TextMuted)
                    }
                },
                containerColor = SurfaceWhite,
                shape = RoundedCornerShape(16.dp)
            )
        }

        if (showSellDialog) {
            val invoicePrice = contract?.buyout_price?.takeIf { it > 0 } ?: 0.0
            val ageMonths = contract?.let { DateUtils.monthsBetween(it.start_date) } ?: 0
            val isAgeAcceptable = invoicePrice > 0 && ageMonths <= 9
            val buyoutRatePercent = if (ageMonths <= 6) 70 else 60
            val buyoutPayout = invoicePrice * (buyoutRatePercent / 100.0)

            AlertDialog(
                onDismissRequest = { showSellDialog = false },
                title = {
                    Column {
                        Text("Sell Phone to App Owner", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            when {
                                invoicePrice <= 0.0 -> "Buyout price not set for this device"
                                ageMonths > 9 -> "Ineligible: phone is $ageMonths months old (limit 9)"
                                else -> "Lock-in complete • Buyout eligible"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAgeAcceptable) SuccessGreen else AlertDark
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftBluePill,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("BUYOUT PRICING TIER RULE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText)
                                Text("• Age ≤ 6 Months: 70% of Invoice Price", fontSize = 11.sp, color = TextDark)
                                Text("• Age 7–9 Months: 60% of Invoice Price", fontSize = 11.sp, color = TextDark)
                                Text("• Age > 9 Months: Not Accepted by App", fontSize = 11.sp, color = Danger, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (invoicePrice <= 0.0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AlertLight,
                                border = BorderStroke(1.dp, AlertDark.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Error, contentDescription = null, tint = AlertDark, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "No verified buyout price is on file for this device. Contact support to set it before selling.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AlertDark
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LightBg,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Original Invoice Price", fontSize = 12.sp, color = TextMuted)
                                    Text(
                                        if (invoicePrice > 0) "₹${invoicePrice.toInt()}" else "Not available",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (invoicePrice > 0) TextDark else TextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Device Age Assessment", fontSize = 12.sp, color = TextMuted)
                                    Text("$ageMonths Months Old", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Applied Buyout Rate", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                                    Text("$buyoutRatePercent%", fontSize = 14.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(color = BorderLight)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("YOUR BUYOUT PAYOUT", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Text(
                                        if (invoicePrice > 0) "₹${buyoutPayout.toInt()}" else "—",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = NavyBlue
                                    )
                                }
                            }
                        }

                        Text("Payout is credited to the UPI ID linked to your account.", fontSize = 11.sp, color = TextMuted)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSellDialog = false
                            contractViewModel.sell(contractId)
                        },
                        enabled = isAgeAcceptable && !state.loading,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Confirm Sell & Receive Payout", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSellDialog = false }) {
                        Text("Cancel", color = TextMuted)
                    }
                },
                containerColor = SurfaceWhite,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

private enum class NodeStatus { PAID, CURRENT, FUTURE }

@Composable
private fun TimelineNode(label: String, subtext: String, status: NodeStatus, isFinal: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when (status) {
                        NodeStatus.PAID -> SuccessBadgeBg
                        NodeStatus.CURRENT -> NavyBlue
                        NodeStatus.FUTURE -> LightBg
                    }
                )
                .border(
                    1.dp,
                    when (status) {
                        NodeStatus.PAID -> SuccessGreen
                        NodeStatus.CURRENT -> NavyBlue
                        NodeStatus.FUTURE -> BorderLight
                    },
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            when (status) {
                NodeStatus.PAID -> Icon(Icons.Default.Check, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(14.dp))
                NodeStatus.CURRENT -> Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                NodeStatus.FUTURE -> {
                    if (isFinal) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    } else {
                        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            subtext,
            fontSize = 10.sp,
            fontWeight = if (status == NodeStatus.CURRENT) FontWeight.Bold else FontWeight.Medium,
            color = if (status == NodeStatus.CURRENT) NavyBlue else TextMuted
        )
    }
}

@Composable
private fun RowScope.TimelineConnector(isCompleted: Boolean) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(2.dp)
            .padding(horizontal = 4.dp)
            .background(if (isCompleted) NavyBlue else BorderLight)
    )
}

@Composable
private fun HistoryItem(
    title: String,
    amount: String,
    subtitle: String,
    paidDate: String,
    actionLabel: String,
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector,
    isPaid: Boolean = true,
    onAction: (() -> Unit)? = null
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, fontSize = 11.sp, color = TextMuted)
            }
            Text(amount, fontSize = 15.sp, fontWeight = FontWeight.Black, color = TextDark)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (isPaid) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = if (isPaid) SuccessGreen else AlertDark,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(paidDate, fontSize = 11.sp, color = TextMuted)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = if (onAction != null) Modifier.clickable { onAction() } else Modifier
            ) {
                Text(
                    actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (onAction != null) BrandBlue else TextMuted
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    actionIcon,
                    contentDescription = null,
                    tint = if (onAction != null) BrandBlue else TextMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}


@Composable
private fun EditDeliveryDialog(
    initial: ContractDeliveryDto?,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (DeliveryAddressDto) -> Unit
) {
    var recipient by remember(initial) { mutableStateOf(initial?.recipient.orEmpty()) }
    var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
    var address by remember(initial) { mutableStateOf(initial?.address.orEmpty()) }
    var landmark by remember(initial) { mutableStateOf(initial?.landmark.orEmpty()) }
    var city by remember(initial) { mutableStateOf(initial?.city ?: "Mumbai") }
    var stateName by remember(initial) { mutableStateOf(initial?.state ?: "Maharashtra") }
    var pincode by remember(initial) { mutableStateOf(initial?.pincode.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val isValid = address.isNotBlank() && pincode.length == 6 && pincode.all { it.isDigit() }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Edit Delivery Address", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Receiver name", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 10 && it.all { ch -> ch.isDigit() }) phone = it },
                    label = { Text("Contact number", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Flat / House no, Street", fontSize = 12.sp) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text("Landmark (optional)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stateName,
                        onValueChange = { stateName = it },
                        label = { Text("State", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pincode,
                    onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) { pincode = it; validationError = null } },
                    label = { Text("Pincode", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                val shownError = validationError ?: error?.replace("\"", "")?.take(140)
                if (!shownError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(shownError, fontSize = 11.sp, color = Danger, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isValid) {
                        validationError = "Enter your full address and a valid 6-digit pincode."
                        return@Button
                    }
                    onSave(
                        DeliveryAddressDto(
                            recipient = recipient.ifBlank { null },
                            phone = phone.ifBlank { null },
                            address = address,
                            landmark = landmark.ifBlank { null },
                            city = city.ifBlank { null },
                            state = stateName.ifBlank { null },
                            pincode = pincode
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                enabled = !saving
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Save & update courier", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !saving) {
                Text("Close", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    )
}
