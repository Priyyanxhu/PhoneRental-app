package com.phonerental.app.ui.screens.feedback

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.FeedbackViewModel

@Composable
fun RatingScreen(
    contractId: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: FeedbackViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var stars by remember { mutableIntStateOf(0) }
    var review by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("overall") }

    Scaffold(
        topBar = { DetailTopBar(title = "Rate your experience", onBack = onBack, onNotificationClick = { onNavigate("notifications") }, onProfileClick = { onNavigate("profile") }) },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("How was your rental?", fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextDark)
            Text("Your feedback keeps the marketplace trustworthy.", fontSize = 12.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(18.dp))

            Surface(color = SurfaceWhite, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 1..5) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = "$i star",
                                tint = if (i <= stars) Color(0xFFFFB300) else BorderLight,
                                modifier = Modifier.size(38.dp).clickable { stars = i }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        when (stars) { 0 -> "Tap to rate"; 1 -> "Poor"; 2 -> "Fair"; 3 -> "Good"; 4 -> "Great"; else -> "Excellent" },
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("device", "communication", "timeliness", "overall").forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, fontSize = 12.sp) })
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = review,
                onValueChange = { review = it },
                label = { Text("Review (optional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
            ErrorBanner(state.error)
            InfoBanner(state.message)
            Spacer(modifier = Modifier.height(8.dp))

            PrimaryNavyButton(
                text = "Submit Rating",
                onClick = { viewModel.rate(contractId, stars, review.ifBlank { null }, category) },
                enabled = stars > 0,
                loading = state.submitting
            )
        }
    }
}

@Composable
fun DisputeScreen(
    contractId: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: FeedbackViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var reason by remember { mutableStateOf("") }

    Scaffold(
        topBar = { DetailTopBar(title = "Raise a dispute", onBack = onBack, onNotificationClick = { onNavigate("notifications") }, onProfileClick = { onNavigate("profile") }) },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Surface(color = AlertLight, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Describe the issue clearly. Our support team reviews every dispute within 48 hours. Attach evidence links in the description if available.",
                    fontSize = 11.sp, color = AlertDark, modifier = Modifier.padding(12.dp), lineHeight = 16.sp
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("What went wrong?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 5,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            ErrorBanner(state.error)
            InfoBanner(state.message)
            Spacer(modifier = Modifier.height(8.dp))
            PrimaryNavyButton(
                text = "Submit Dispute",
                onClick = { viewModel.dispute(contractId, reason.trim()) },
                enabled = reason.trim().length >= 10,
                loading = state.submitting
            )
        }
    }
}
