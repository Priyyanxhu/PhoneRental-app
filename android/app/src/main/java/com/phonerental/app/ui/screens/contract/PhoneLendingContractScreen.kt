package com.phonerental.app.ui.screens.contract

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.DetailTopBar
import com.phonerental.app.ui.components.PrimaryNavyButton
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ProfileViewModel

@Composable
fun PhoneLendingContractScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val user by viewModel.user.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.load()
    }

    val userName = user?.full_name?.ifBlank { "Lender / Customer" } ?: "Lender / Customer"
    val userEmail = user?.email.orEmpty()
    val upiId = user?.upi_id?.ifBlank { "Primary UPI ID" } ?: "Primary UPI ID"

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "5-Month Phone Lending Contract",
                onBack = onBack
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // FULL CONTRACT CLAUSES
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Legal Agreement",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )

                    // Clause 1
                    ContractClauseItem(
                        number = "1",
                        title = "Mandatory 5-Month Lock-in Lease Term",
                        body = "The Lender agrees to lease and lend their verified smartphone to PhoneRent for a fixed 5-month mandatory lock-in period. The phone will be safely listed on the PhoneRent platform for verified renters."
                    )

                    // Clause 2
                    ContractClauseItem(
                        number = "2",
                        title = "Guaranteed Rent Payouts to Primary UPI ID",
                        body = "PhoneRent guarantees fixed monthly lease rent payouts directly credited to the Lender's registered UPI VPA ID ($upiId) on the 1st of every calendar month without delay."
                    )

                    // Clause 3
                    ContractClauseItem(
                        number = "3",
                        title = "100% Physical Safety & Escrow Protection",
                        body = "PhoneRent assumes 100% financial and legal liability for the smartphone's physical safety, liquid damage, theft, and loss during the lease term. A ₹3,000 security deposit per device is held safely in escrow."
                    )

                    // Clause 4
                    ContractClauseItem(
                        number = "4",
                        title = "Doorstep Logistics & IMEI Verification",
                        body = "Free doorstep pickup, hardware diagnostic audit, and IMEI matching will be conducted by an authorized PhoneRent logistics executive before activating monthly rent payouts."
                    )

                    // Clause 5
                    ContractClauseItem(
                        number = "5",
                        title = "Post-Lease Options (Return, Buyout or Renewal)",
                        body = "At the end of the 5-month lending contract, the Lender can choose to: (a) receive their phone back at doorstep in original condition, (b) sell the phone via post-lease buyout, or (c) extend the contract for another term."
                    )
                }
            }

            // Legal Signoff Callout
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "DIGITALLY SIGNED & VERIFIED BY PHONERENT ESCROW TRUST",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF64748B),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Contract Hash: PR-CONTRACT-5M-${user?.id?.take(8)?.uppercase() ?: "VERIFIED"}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Authorized by PhoneRent Technologies Private Limited",
                        fontSize = 11.sp,
                        color = Color(0xFF475569)
                    )
                }
            }

            // Download PDF & Back Actions
            OutlinedButton(
                onClick = {
                    Toast.makeText(context, "Downloading 5-Month Phone Lending Contract PDF...", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF0F172A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download Legal Contract PDF", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            }

            PrimaryNavyButton(
                text = "Back to Profile",
                onClick = onBack
            )
        }
    }
}

@Composable
private fun ContractClauseItem(
    number: String,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = body,
                fontSize = 12.sp,
                color = Color(0xFF475569),
                lineHeight = 17.sp,
                textAlign = TextAlign.Justify
            )
        }
    }
}
