package com.phonerental.app.ui.screens.delivery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.ContractDto
import com.phonerental.app.data.remote.dto.DeliveryAddressDto
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ContractViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryManagementScreen(
    onBack: () -> Unit,
    onNavigateToTracking: (waybill: String, model: String, pincode: String) -> Unit = { _, _, _ -> },
    contractViewModel: ContractViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val contractState by contractViewModel.state.collectAsState()

    var selectedTab by remember { mutableStateOf(1) } // Default to Active Deliveries
    val tabs = listOf("My Address", "Active Deliveries", "Past Deliveries")

    // Saved default delivery address state
    var recipientName by remember { mutableStateOf("Anup Karmakar") }
    var phone by remember { mutableStateOf("9820123456") }
    var addressLine by remember { mutableStateOf("Flat 402, Sunshine Heights, Main Street, Andheri West") }
    var landmark by remember { mutableStateOf("Near Central Park Metro Station") }
    var city by remember { mutableStateOf("Mumbai") }
    var state by remember { mutableStateOf("Maharashtra") }
    var pincode by remember { mutableStateOf("400001") }

    // Dialog States
    var showAddressEditDialog by remember { mutableStateOf(false) }
    var activeContractForAddressEdit by remember { mutableStateOf<String?>(null) }

    var showCancelConfirmDialog by remember { mutableStateOf(false) }
    var contractToCancelId by remember { mutableStateOf<String?>(null) }
    var contractToCancelModel by remember { mutableStateOf("Samsung Galaxy S23 Ultra") }

    // Demo active order for immediate testing if no live contracts loaded
    var demoOrderCancelled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        contractViewModel.loadContracts()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("Delivery & Orders", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tab Selection
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceWhite,
                contentColor = NavyBlue,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        text = {
                            Text(
                                title,
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        modifier = Modifier.defaultMinSize(minWidth = 110.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (selectedTab) {
                0 -> {
                    // TAB 1: My Address
                    AddressManagementTabContent(
                        recipientName = recipientName,
                        phone = phone,
                        addressLine = addressLine,
                        landmark = landmark,
                        city = city,
                        state = state,
                        pincode = pincode,
                        onEditClick = {
                            activeContractForAddressEdit = null
                            showAddressEditDialog = true
                        }
                    )
                }
                1 -> {
                    // TAB 2: Active Deliveries & Orders
                    val activeContracts = contractState.contracts.filter {
                        it.status != "cancelled" && it.status != "completed" && it.status != "returned"
                    }

                    if (activeContracts.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(activeContracts) { contract ->
                                OrderDeliveryCard(
                                    orderId = contract.id.take(8).uppercase(),
                                    phoneTitle = "Lease #${contract.id.take(8)}",
                                    status = contract.delivery_status ?: contract.status,
                                    recipient = contract.delivery_recipient ?: recipientName,
                                    address = contract.delivery_address ?: addressLine,
                                    pincode = contract.delivery_pincode ?: pincode,
                                    onUpdateAddress = {
                                        activeContractForAddressEdit = contract.id
                                        showAddressEditDialog = true
                                    },
                                    onCancelOrder = {
                                        contractToCancelId = contract.id
                                        contractToCancelModel = "Lease #${contract.id.take(8)}"
                                        showCancelConfirmDialog = true
                                    },
                                    onTrack = {
                                        contract.delivery_waybill?.let { wb ->
                                            onNavigateToTracking(wb, "Lease #${contract.id.take(8)}", contract.delivery_pincode ?: pincode)
                                        }
                                    }
                                )
                            }
                        }
                    } else if (!demoOrderCancelled) {
                        // Demo order for quick local interaction
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OrderDeliveryCard(
                                orderId = "PR-2026-LE5874",
                                phoneTitle = "Samsung Galaxy S23 Ultra (Phantom Black • 12GB/256GB)",
                                status = "Order Confirmed - Doorstep Courier",
                                recipient = recipientName,
                                address = "$addressLine\nLandmark: $landmark",
                                pincode = "$pincode • $city, $state",
                                onUpdateAddress = {
                                    activeContractForAddressEdit = "PR-2026-LE5874"
                                    showAddressEditDialog = true
                                },
                                onCancelOrder = {
                                    contractToCancelId = "PR-2026-LE5874"
                                    contractToCancelModel = "Samsung Galaxy S23 Ultra"
                                    showCancelConfirmDialog = true
                                },
                                onTrack = {
                                    onNavigateToTracking("SR-DEL-984210", "Samsung Galaxy S23 Ultra", pincode)
                                }
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "No Active Deliveries",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Your order has been cancelled or fulfilled.",
                                    fontSize = 13.sp,
                                    color = TextMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                2 -> {
                    // TAB 3: Past Deliveries
                    PastDeliveriesTabContent(demoOrderCancelled = demoOrderCancelled)
                }
            }
        }
    }

    // 1. UPDATE ADDRESS DIALOG
    if (showAddressEditDialog) {
        UpdateAddressDialog(
            initialRecipient = recipientName,
            initialPhone = phone,
            initialAddress = addressLine,
            initialLandmark = landmark,
            initialCity = city,
            initialState = state,
            initialPincode = pincode,
            onDismiss = { showAddressEditDialog = false },
            onSave = { newRecipient, newPhone, newAddress, newLandmark, newCity, newState, newPincode ->
                recipientName = newRecipient
                phone = newPhone
                addressLine = newAddress
                landmark = newLandmark
                city = newCity
                state = newState
                pincode = newPincode

                val contractId = activeContractForAddressEdit
                if (contractId != null && contractId != "PR-2026-LE5874") {
                    contractViewModel.updateDelivery(
                        contractId = contractId,
                        delivery = DeliveryAddressDto(
                            recipient = newRecipient,
                            phone = newPhone,
                            address = newAddress,
                            landmark = newLandmark,
                            city = newCity,
                            state = newState,
                            pincode = newPincode
                        )
                    ) { success, msg ->
                        scope.launch {
                            snackbarHostState.showSnackbar(msg ?: if (success) "Address updated" else "Update failed")
                        }
                    }
                } else {
                    scope.launch {
                        snackbarHostState.showSnackbar("Doorstep delivery address updated successfully!")
                    }
                }
                showAddressEditDialog = false
            }
        )
    }

    // 2. CANCEL ORDER CONFIRMATION DIALOG
    if (showCancelConfirmDialog) {
        CancelOrderDialog(
            phoneModel = contractToCancelModel,
            onDismiss = { showCancelConfirmDialog = false },
            onConfirmCancel = { reason ->
                val contractId = contractToCancelId
                if (contractId != null && contractId != "PR-2026-LE5874") {
                    contractViewModel.cancelDelivery(contractId, reason) { success, msg ->
                        scope.launch {
                            snackbarHostState.showSnackbar(msg ?: "Order cancelled successfully")
                        }
                    }
                } else {
                    demoOrderCancelled = true
                    scope.launch {
                        snackbarHostState.showSnackbar("Order #PR-2026-LE5874 has been cancelled successfully.")
                    }
                }
                showCancelConfirmDialog = false
            }
        )
    }
}

@Composable
private fun OrderDeliveryCard(
    orderId: String,
    phoneTitle: String,
    status: String,
    recipient: String,
    address: String,
    pincode: String,
    onUpdateAddress: () -> Unit,
    onCancelOrder: () -> Unit,
    onTrack: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header: Order ID & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Order #$orderId",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                ) {
                    Text(
                        text = status.replace("_", " ").uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Phone details
            Text(
                text = phoneTitle,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0F172A)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Delivery Address Box
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = NavyBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Delivery Recipient: $recipient",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = address,
                        fontSize = 11.sp,
                        color = Color(0xFF475569),
                        lineHeight = 15.sp
                    )
                    Text(
                        text = "Pincode: $pincode",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons: Update Address & Cancel Order
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onUpdateAddress,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NavyBlue),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Outlined.EditLocation,
                        contentDescription = null,
                        tint = NavyBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Update Address",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyBlue
                    )
                }

                Button(
                    onClick = onCancelOrder,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEF2F2)),
                    border = BorderStroke(1.dp, Color(0xFFFECACA)),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Outlined.Cancel,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Cancel Order",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddressManagementTabContent(
    recipientName: String,
    phone: String,
    addressLine: String,
    landmark: String,
    city: String,
    state: String,
    pincode: String,
    onEditClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEFF6FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Home,
                                contentDescription = null,
                                tint = NavyBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Doorstep Delivery Address",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                "Default for all rental deliveries",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9))
                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(recipientName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("•  $phone", fontSize = 12.sp, color = TextMuted)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(addressLine, fontSize = 12.sp, color = Color(0xFF334155), lineHeight = 16.sp)
                        if (landmark.isNotBlank()) {
                            Text("Landmark: $landmark", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Text("Pincode: $pincode • $city, $state", fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }

        // Action button to open edit form
        Button(
            onClick = onEditClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
        ) {
            Icon(Icons.Outlined.EditLocation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Update Delivery Address", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PastDeliveriesTabContent(demoOrderCancelled: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (demoOrderCancelled) {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Order #PR-2026-LE5874", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Surface(
                            color = Color(0xFFFEF2F2),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "CANCELLED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Samsung Galaxy S23 Ultra", fontSize = 13.sp, color = TextMuted)
                    Text("Cancelled by user • Any escrow deposit has been released", fontSize = 11.sp, color = Color(0xFF64748B))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "All previous rental fulfillments and returned devices appear here.",
                fontSize = 12.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------- DIALOG 1: UPDATE ADDRESS ----------------
@Composable
private fun UpdateAddressDialog(
    initialRecipient: String,
    initialPhone: String,
    initialAddress: String,
    initialLandmark: String,
    initialCity: String,
    initialState: String,
    initialPincode: String,
    onDismiss: () -> Unit,
    onSave: (recipient: String, phone: String, address: String, landmark: String, city: String, state: String, pincode: String) -> Unit
) {
    var recipient by remember { mutableStateOf(initialRecipient) }
    var phoneInput by remember { mutableStateOf(initialPhone) }
    var addressInput by remember { mutableStateOf(initialAddress) }
    var landmarkInput by remember { mutableStateOf(initialLandmark) }
    var cityInput by remember { mutableStateOf(initialCity) }
    var stateInput by remember { mutableStateOf(initialState) }
    var pincodeInput by remember { mutableStateOf(initialPincode) }
    var errorMessage by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Update Delivery Address",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF64748B))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Contact Phone (10-digit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    label = { Text("Flat / House No. / Street Address") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = landmarkInput,
                    onValueChange = { landmarkInput = it },
                    label = { Text("Landmark (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = pincodeInput,
                        onValueChange = { pincodeInput = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Pincode (6-digit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (errorMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMessage, color = Color(0xFFDC2626), fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (recipient.isBlank() || addressInput.isBlank() || pincodeInput.length < 6) {
                                errorMessage = "Please enter valid recipient, address, and 6-digit pincode."
                                return@Button
                            }
                            onSave(recipient, phoneInput, addressInput, landmarkInput, cityInput, stateInput, pincodeInput)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
                    ) {
                        Text("Save Address", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ---------------- DIALOG 2: CANCEL ORDER ----------------
@Composable
private fun CancelOrderDialog(
    phoneModel: String,
    onDismiss: () -> Unit,
    onConfirmCancel: (reason: String) -> Unit
) {
    val reasons = listOf(
        "Changed my mind",
        "Wrong delivery address entered",
        "Selected incorrect phone model / storage",
        "Delivery time too long",
        "Other reason"
    )
    var selectedReason by remember { mutableStateOf(reasons[0]) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF2F2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "Cancel Delivery Order?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Are you sure you want to cancel your order for $phoneModel? If doorstep courier dispatch has been scheduled, it will be halted.",
                    fontSize = 12.sp,
                    color = Color(0xFF475569),
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Reason for cancellation:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0F172A)
                )

                Spacer(modifier = Modifier.height(6.dp))

                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFDC2626))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(reason, fontSize = 12.sp, color = Color(0xFF334155))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Keep Order")
                    }

                    Button(
                        onClick = { onConfirmCancel(selectedReason) },
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text("Confirm Cancel", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
