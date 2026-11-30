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
import com.phonerental.app.util.LegalDocument
import com.phonerental.app.util.legalSectionsFromMarkdown
import com.phonerental.app.util.resolveLegalPlaceholders
import com.phonerental.app.viewmodel.LegalPageViewModel
import com.phonerental.app.viewmodel.ProfileViewModel

@Composable
fun PhoneLendingContractScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    legalViewModel: LegalPageViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val user by viewModel.user.collectAsState()
    val legalState by legalViewModel.state.collectAsState()
    val document = LegalDocument.CONTRACT

    LaunchedEffect(Unit) {
        viewModel.load()
        legalViewModel.load(document.urlPath.trimStart('/'))
    }

    val userName = user?.full_name?.ifBlank { "Verified Lender" } ?: "Verified Lender"
    val uniqueId = user?.formattedUserCode ?: "PR-USR-${user?.id?.take(8)?.uppercase() ?: "VERIFIED"}"
    val userPhone = user?.phone.orEmpty()
    val upiId = user?.upi_id?.ifBlank { "Primary UPI ID" } ?: "Primary UPI ID"
    val sections = remember(legalState.content, userName, uniqueId, upiId, userPhone) {
        val raw = legalSectionsFromMarkdown(legalState.content).ifEmpty { document.sections }
        raw.map { (title, body) ->
            title to resolveLegalPlaceholders(
                text = body,
                userName = userName,
                uniqueId = uniqueId,
                upiId = upiId,
                phone = userPhone
            )
        }
    }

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

                    Surface(
                        color = Color(0xFFF0FDF4),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "VOLUNTARY CONSENT & REGISTERED LENDER IDENTITY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF166534),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Lender Name: $userName  |  Unique ID: $uniqueId",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "I, $userName (Unique ID: $uniqueId), affirm that I am legally giving my smartphone on rent to PhoneRent voluntarily out of my own free will without any coercion.",
                                fontSize = 11.5.sp,
                                color = Color(0xFF1E293B),
                                lineHeight = 16.sp
                            )
                        }
                    }

                    sections.forEachIndexed { index, (sectionTitle, sectionBody) ->
                        ContractClauseItem(
                            number = "${index + 1}",
                            title = sectionTitle,
                            body = sectionBody
                        )
                    }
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
                        text = "Signed By: $userName ($uniqueId)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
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
