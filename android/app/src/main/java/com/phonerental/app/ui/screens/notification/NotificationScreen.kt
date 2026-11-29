package com.phonerental.app.ui.screens.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.NotificationDto
import com.phonerental.app.ui.components.PhoneRentBottomNav
import com.phonerental.app.ui.components.SkeletonList
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.viewmodel.NotificationViewModel

private fun timeAgo(iso: String?): String = DateUtils.timeAgo(iso)

private fun iconFor(type: String): Pair<ImageVector, Color> = when (type) {
    "payment" -> Icons.Outlined.Payment to NavyBlue
    "payout" -> Icons.Outlined.AccountBalanceWallet to SuccessGreen
    "rental", "listing" -> Icons.Outlined.Smartphone to BrandBlue
    "logistics" -> Icons.Outlined.LocalShipping to NavyBlue
    "security" -> Icons.Outlined.Security to NavyBlue
    "dispute" -> Icons.Outlined.Gavel to Danger
    "rating" -> Icons.Outlined.StarBorder to Warning
    "chat" -> Icons.Outlined.ChatBubbleOutline to BrandBlue
    "referral" -> Icons.Outlined.CardGiftcard to SuccessGreen
    else -> Icons.Outlined.Notifications to NavyBlue
}

private fun categoryFor(type: String): String = when (type) {
    "payment", "payout" -> "Rent & Escrow"
    "rental", "listing" -> "Rentals"
    "logistics" -> "Logistics"
    "security", "dispute" -> "Security"
    "chat", "referral", "rating" -> "Social"
    else -> "System"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: NotificationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var selectedCategory by remember { mutableStateOf("All") }
    var showPreferencesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.load() }

    val categories = listOf("All", "Rent & Escrow", "Rentals", "Logistics", "Security", "Social")
    val unreadCount = state.items.count { !it.isRead }
    val filtered = remember(state.items, selectedCategory) {
        if (selectedCategory == "All") state.items
        else state.items.filter { categoryFor(it.type) == selectedCategory }
    }

    Scaffold(
        topBar = {
            Surface(color = SurfaceWhite, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Notifications", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        if (unreadCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(12.dp), color = Danger.copy(alpha = 0.1f)) {
                                Text(
                                    "$unreadCount New",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Danger,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (unreadCount > 0) {
                            TextButton(
                                onClick = { viewModel.markAllRead() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Mark read", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrandBlue)
                            }
                        }
                        IconButton(onClick = { showPreferencesDialog = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.Tune, contentDescription = "Settings", tint = NavyBlue, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        },
        bottomBar = {
            PhoneRentBottomNav(currentRoute = "profile", onNavigate = onNavigate)
        },
        containerColor = LightBg
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) NavyBlue else SurfaceWhite,
                            border = BorderStroke(1.dp, if (isSelected) NavyBlue else BorderLight),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                cat,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) SurfaceWhite else TextDark,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            if (state.loading && state.items.isEmpty()) {
                item {
                    SkeletonList(count = 4, modifier = Modifier.padding(vertical = 8.dp))
                }
            } else if (filtered.isEmpty()) {
                item {
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(56.dp).clip(CircleShape).background(SoftBluePill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.NotificationsNone, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No notifications", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                if (state.error != null) state.error!! else "You're all caught up with your device and escrow updates.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            if (state.error != null) {
                                Button(
                                    onClick = { viewModel.load() },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    Text("Retry", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onNavigate("browse") },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    Text("Explore devices", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NavyBlue)
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { notif ->
                    NotificationCard(
                        notification = notif,
                        onClick = {
                            viewModel.markRead(notif.id)
                            when (notif.type) {
                                "payment", "payout" -> onNavigate("payments")
                                "rental", "listing" -> onNavigate("my_contracts")
                                "logistics" -> onNavigate("delivery_tracking/SRK893472195/Smartphone/400050")
                                "security" -> onNavigate("profile")
                                "chat" -> onNavigate("chat_list")
                                else -> {}
                            }
                        }
                    )
                }
            }
        }
    }

    if (showPreferencesDialog) {
        NotificationPreferencesDialog(onDismiss = { showPreferencesDialog = false })
    }
}

@Composable
private fun NotificationCard(notification: NotificationDto, onClick: () -> Unit) {
    val (icon, iconColor) = iconFor(notification.type)
    val bg = when (notification.type) {
        "payment" -> SoftBluePill
        "dispute" -> Danger.copy(alpha = 0.08f)
        "rating" -> AlertLight
        else -> SoftBluePill
    }
    val isRead = notification.isRead

    Surface(
        color = if (isRead) SurfaceWhite else Color(0xFFF8FAFC),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isRead) BorderLight else BrandBlue.copy(alpha = 0.35f)),
        shadowElevation = if (isRead) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            notification.title,
                            fontSize = 13.5.sp,
                            fontWeight = if (isRead) FontWeight.SemiBold else FontWeight.Bold,
                            color = TextDark
                        )
                        if (!isRead) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(BrandBlue))
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        notification.body.orEmpty(),
                        fontSize = 11.5.sp,
                        color = if (isRead) TextMuted else TextDark.copy(alpha = 0.85f),
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(timeAgo(notification.created_at), fontSize = 10.sp, color = TextSubtle, fontWeight = FontWeight.Medium)
                Text(categoryFor(notification.type), fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun NotificationPreferencesDialog(onDismiss: () -> Unit) {
    var pushEnabled by remember { mutableStateOf(true) }
    var paymentAlerts by remember { mutableStateOf(true) }
    var rentalAlerts by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notification Preferences", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Control which alerts reach your phone.", fontSize = 12.sp, color = TextMuted)
                PreferenceToggleRow("Push Notifications", "Real-time payment & audit pings", pushEnabled) { pushEnabled = it }
                PreferenceToggleRow("Payment Reminders", "D-3, D-1 and due-date rent alerts", paymentAlerts) { paymentAlerts = it }
                PreferenceToggleRow("Rental Updates", "Accept, handoff, and contract expiry", rentalAlerts) { rentalAlerts = it }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite)
            ) {
                Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun PreferenceToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Text(subtitle, fontSize = 10.sp, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SurfaceWhite,
                checkedTrackColor = NavyBlue,
                uncheckedTrackColor = Color(0xFFE2E8F0)
            )
        )
    }
}
