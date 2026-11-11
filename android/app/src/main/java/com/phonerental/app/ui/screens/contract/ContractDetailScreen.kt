package com.phonerental.app.ui.screens.contract

import android.app.Activity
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.navigation.Routes
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.RazorpayHelper
import com.phonerental.app.viewmodel.ContractViewModel
import com.phonerental.app.viewmodel.PaymentViewModel
import com.phonerental.app.viewmodel.ContractActionsViewModel

@Composable
fun ContractDetailScreen(
    contractId: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    contractViewModel: ContractViewModel = hiltViewModel(),
    paymentViewModel: PaymentViewModel = hiltViewModel(),
    contractActionsViewModel: ContractActionsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by contractViewModel.state.collectAsState()
    val paymentState by paymentViewModel.state.collectAsState()
    val actionState by contractActionsViewModel.state.collectAsState()

    LaunchedEffect(contractId) {
        if (!contractId.startsWith("contract-demo-")) {
            contractViewModel.loadContract(contractId)
        }
    }

    LaunchedEffect(actionState.message) {
        if (!actionState.message.isNullOrBlank() && !contractId.startsWith("contract-demo-")) {
            contractViewModel.loadContract(contractId)
        }
    }

    val contract = state.contract
    val activeContract = if (!contractId.startsWith("contract-demo-")) contract else null
    val isDemo = activeContract == null
    var paymentFeedback by remember { mutableStateOf<String?>(null) }
    var paymentError by remember { mutableStateOf<String?>(null) }

    val phoneModel = activeContract?.let { "${it.brand ?: "Google"} ${it.model ?: "Pixel 8 Pro"}" } ?: "Google Pixel 8 Pro"
    val monthlyRent = activeContract?.monthly_rent ?: 2450.0
    val baseRent = activeContract?.let { it.monthly_rent / 0.70 } ?: 3500.0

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
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            var imgErr by remember { mutableStateOf(false) }
                            if (!imgErr) {
                                AsyncImage(
                                    model = "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=300&auto=format&fit=crop",
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    onError = { imgErr = true },
                                    modifier = Modifier.fillMaxSize().padding(6.dp)
                                )
                            }
                            if (imgErr) {
                                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(32.dp))
                            }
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
                            Text("• Pristine Condition", fontSize = 11.sp, color = SuccessGreen)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Lender Info Row
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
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

            Spacer(modifier = Modifier.height(16.dp))

            // Contract Actions
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Contract Actions", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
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
                            onCheckedChange = { if (!isDemo) contractActionsViewModel.toggleInsurance(contractId, it) },
                            enabled = !isDemo && !actionState.loading
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { if (!isDemo) contractActionsViewModel.extend(contractId, 1) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isDemo && !actionState.loading
                        ) { Text("Extend +1 mo", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        OutlinedButton(
                            onClick = { if (!isDemo) contractActionsViewModel.earlyReturn(contractId) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isDemo && !actionState.loading
                        ) { Text("Return early", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(Routes.handoff(contractId, "checkout", contract?.handoff_token)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isDemo
                        ) { Text("Handover code", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        OutlinedButton(
                            onClick = { onNavigate(Routes.handoff(contractId, "checkin", contract?.handoff_token)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isDemo
                        ) { Text("Return device", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(Routes.rateContract(contractId)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isDemo
                        ) { Text("Rate rental", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        OutlinedButton(
                            onClick = { onNavigate(Routes.disputeContract(contractId)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isDemo
                        ) { Text("Raise dispute", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            val awb = contract?.id?.takeLast(8)?.let { "DLH$it" } ?: "DLHV9876543210"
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
                        Text("Track Doorstep Delivery (Delhivery)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    ErrorBanner(actionState.error) { contractActionsViewModel.clearError() }
                    InfoBanner(actionState.message)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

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

            // Upcoming Payment Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Due Date Header
                    Surface(shape = RoundedCornerShape(8.dp), color = AlertLight, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = AlertDark, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Due in 3 days (Nov 15, 2026)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AlertDark)
                            }
                            Surface(shape = RoundedCornerShape(4.dp), color = SurfaceWhite) {
                                Text("Immediate", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AlertDark, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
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
                                Text("Base ₹${baseRent.toInt()}", fontSize = 11.sp, color = TextMuted)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("(30% Age Discount applied)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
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

                    // Pay Rent Button
                    PrimaryNavyButton(
                        text = "Pay Monthly Rent via Razorpay / UPI",
                        onClick = {
                            paymentError = null
                            paymentFeedback = null
                            if (isDemo) {
                                paymentFeedback = "Escrow Rent Payment of ₹${monthlyRent.toInt()} verified via UPI."
                            } else {
                                paymentViewModel.initiate(contractId, monthlyRent) { orderId, key ->
                                    val act = context as? Activity
                                    if (act != null) {
                                        RazorpayHelper.openCheckout(
                                            activity = act,
                                            key = key,
                                            orderId = orderId,
                                            amountPaise = (monthlyRent * 100).toLong(),
                                            onSuccess = { paymentId ->
                                                paymentFeedback = "Payment successful ($paymentId)"
                                                contractViewModel.loadContract(contractId)
                                            },
                                            onError = { errMsg ->
                                                paymentError = errMsg
                                            }
                                        )
                                    } else {
                                        paymentError = "Unable to open checkout from current context."
                                    }
                                }
                            }
                        },
                        loading = paymentState.loading
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Text("✓ UPI Instant", fontSize = 10.sp, color = TextMuted)
                        Text("✓ Zero Forex Markup", fontSize = 10.sp, color = TextMuted)
                        Text("✓ 256-Bit TLS", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Payment History (2 Completed)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Payment History", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text("2 Completed", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Item 1
                    HistoryItem(
                        title = "Month 1 Rent + Security Deposit",
                        amount = "₹7,450",
                        subtitle = "₹2,450 rent + ₹5,000 refundable escrow deposit",
                        paidDate = "Paid on Oct 15, 2026",
                        actionLabel = "Tax Invoice (PDF)",
                        actionIcon = Icons.Outlined.FileDownload
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Item 2
                    HistoryItem(
                        title = "Mandatory Inspection & Courier Fee",
                        amount = "₹250",
                        subtitle = "Hardware diagnostic scan & insured logistics",
                        paidDate = "Paid on Oct 12, 2026",
                        actionLabel = "Receipt",
                        actionIcon = Icons.Outlined.Receipt
                    )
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
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Signed Agreement", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("PDF • 1.4 MB", fontSize = 10.sp, color = TextMuted)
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
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector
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
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(paidDate, fontSize = 11.sp, color = TextMuted)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { }
            ) {
                Text(actionLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandBlue)
                Spacer(modifier = Modifier.width(2.dp))
                Icon(actionIcon, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
            }
        }
    }
}
