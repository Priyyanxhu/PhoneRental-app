package com.phonerental.app.ui.screens.growth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.GrowthViewModel

@Composable
fun GrowthScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: GrowthViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var code by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = { DetailTopBar(title = "Rewards & Payouts", onBack = onBack, onNotificationClick = { onNavigate("notifications") }, onProfileClick = { onNavigate("profile") }) },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            ErrorBanner(state.error) { viewModel.clearFeedback() }
            InfoBanner(state.message)
            Spacer(modifier = Modifier.height(8.dp))

            SectionCard(icon = Icons.Outlined.CardGiftcard, title = "Refer & Earn", subtitle = "Both sides get rewarded when your invite completes a rental.") {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Referral code") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                PrimaryNavyButton(
                    text = "Redeem Code",
                    onClick = { viewModel.redeem(code) },
                    enabled = code.isNotBlank(),
                    loading = state.loading,
                    trailingArrow = false
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (state.referrals.isEmpty()) {
                    Text("No referrals yet.", fontSize = 11.sp, color = TextMuted)
                } else {
                    state.referrals.forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(r.code, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                                Text(r.status, fontSize = 10.sp, color = TextMuted)
                            }
                            Text("+ INR ${r.reward_amount.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            SectionCard(icon = Icons.Outlined.AccountBalanceWallet, title = "Lender Payouts", subtitle = "Request settlement of collected rent to your linked bank account.") {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (INR)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                PrimaryNavyButton(
                    text = "Request Payout",
                    onClick = { viewModel.requestPayout(amount.toDoubleOrNull()) },
                    enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                    loading = state.loading,
                    trailingArrow = false
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (state.payouts.isEmpty()) {
                    Text("No payout requests yet.", fontSize = 11.sp, color = TextMuted)
                } else {
                    state.payouts.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("INR ${p.amount.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                            Text(p.status, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(subtitle, fontSize = 10.sp, color = TextMuted)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
