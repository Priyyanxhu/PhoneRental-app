package com.phonerental.app.ui.screens.contract

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ContractActionsViewModel

@Composable
fun HandoffScreen(
    contractId: String,
    initialMode: String,
    handoffToken: String?,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: ContractActionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var mode by remember { mutableStateOf(if (initialMode == "checkin") "checkin" else "checkout") }
    var token by remember { mutableStateOf(handoffToken ?: "") }
    var grade by remember { mutableStateOf("Good") }
    var notes by remember { mutableStateOf("") }
    var checkedIn by remember { mutableStateOf(false) }

    LaunchedEffect(state.contract) {
        if (state.contract != null && state.contract?.checked_in_at != null) checkedIn = true
    }

    Scaffold(
        topBar = { DetailTopBar(title = "Handover", onBack = onBack, onNotificationClick = { onNavigate("notifications") }, onProfileClick = { onNavigate("profile") }) },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Device handoff", fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextDark)
            Text("Scan or share the one-time code to confirm the physical handover.", fontSize = 12.sp, color = TextMuted)

            Spacer(modifier = Modifier.height(16.dp))

            if (!handoffToken.isNullOrBlank()) {
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("HANDOVER CODE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(handoffToken, fontSize = 26.sp, fontWeight = FontWeight.Black, color = TextDark, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Show this code to the other party", fontSize = 10.sp, color = TextMuted)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == "checkout", onClick = { mode = "checkout" }, label = { Text("I am handing over", fontSize = 11.sp) })
                FilterChip(selected = mode == "checkin", onClick = { mode = "checkin" }, label = { Text("I am returning", fontSize = 11.sp) })
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("One-time handover code") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
            ErrorBanner(state.error) { viewModel.clearError() }
            InfoBanner(state.message)
            Spacer(modifier = Modifier.height(8.dp))

            PrimaryNavyButton(
                text = if (mode == "checkout") "Confirm Handover" else "Confirm Return",
                onClick = {
                    if (mode == "checkout") viewModel.checkout(contractId, token.trim())
                    else viewModel.checkin(contractId, token.trim())
                },
                enabled = token.trim().length >= 4,
                loading = state.loading
            )

            if (mode == "checkin") {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Return inspection", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text("Record the device condition after check-in.", fontSize = 11.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Excellent", "Good", "Fair", "Poor").forEach { g ->
                        FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text(g, fontSize = 11.sp) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { viewModel.inspect(contractId, grade.lowercase(), notes.ifBlank { null }) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    enabled = checkedIn || state.contract?.checked_in_at != null
                ) {
                    Text(
                        if (checkedIn || state.contract?.checked_in_at != null) "Submit Inspection" else "Confirm return before inspection",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
