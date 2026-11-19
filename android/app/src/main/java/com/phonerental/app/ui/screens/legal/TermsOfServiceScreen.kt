package com.phonerental.app.ui.screens.legal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.DetailTopBar
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.LegalDocument
import com.phonerental.app.util.legalSectionsFromMarkdown
import com.phonerental.app.viewmodel.LegalPageViewModel

@Composable
fun TermsOfServiceScreen(
    onBack: () -> Unit,
    viewModel: LegalPageViewModel = hiltViewModel()
) {
    val document = LegalDocument.TERMS
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.load(document.urlPath.trimStart('/'))
    }

    val sections = remember(state.content) {
        legalSectionsFromMarkdown(state.content).ifEmpty { document.sections }
    }
    val title = state.title?.takeIf { it.isNotBlank() } ?: document.title
    val subtitle = state.subtitle?.takeIf { it.isNotBlank() }
        ?: "PhoneRent 5-Month Lease Master Terms & Escrow Contract Rules"

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Terms of Service",
                onBack = onBack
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
            // Header Hero Banner
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = NavyBlue,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            subtitle,
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sections
            sections.forEachIndexed { index, section ->
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${index + 1}. ",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = NavyBlue
                            )
                            Text(
                                section.first,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            section.second,
                            fontSize = 12.5.sp,
                            color = Color(0xFF475569),
                            lineHeight = 18.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Footer Compliance Card
            Surface(
                color = SuccessBadgeBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Governed under Indian IT Act 2000 & Indian Contract Act 1872",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkGreenText
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
