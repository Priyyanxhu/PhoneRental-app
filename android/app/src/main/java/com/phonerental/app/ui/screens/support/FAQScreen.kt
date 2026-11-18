package com.phonerental.app.ui.screens.support

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.ui.components.DetailTopBar
import com.phonerental.app.ui.theme.*

data class FaqItem(
    val question: String,
    val answer: String,
    val category: String
)

private val faqData = listOf(
    FaqItem(
        question = "How does phone rental work on PhoneRent?",
        answer = "Browse listed smartphones or tablets, choose your desired rental period, complete security verification, and pay the initial rental amount + refundable security deposit. The owner or our courier service will deliver the device safely to your location.",
        category = "Renting"
    ),
    FaqItem(
        question = "How is security deposit handled?",
        answer = "Security deposits are held in an escrow account during the active rental duration. Once the device is returned, inspected, and verified in good condition, the full deposit is refunded to your original payment method within 24–48 hours.",
        category = "Payments"
    ),
    FaqItem(
        question = "What if the device gets damaged or has issues during rental?",
        answer = "All rentals include standard protection coverage. Minor cosmetic wear is accepted. In case of accidental screen or hardware damage, notify support immediately. Damage cost will be calculated according to transparent repair rate cards.",
        category = "Damages"
    ),
    FaqItem(
        question = "How do I list my phone for earning as a lender?",
        answer = "Tap on 'Create Listing' from the home tab or lender dashboard. Provide details (Brand, Model, RAM/Storage, photos, box verification, and invoice proof). Once our AI & manual verification team approves it, your device goes live for renters.",
        category = "Lending"
    ),
    FaqItem(
        question = "How does delivery tracking work?",
        answer = "Once a rental request is approved, a trackable waybill number is assigned. You can monitor the real-time shipping status under 'Track Delivery' using your waybill number and postal code.",
        category = "Delivery"
    ),
    FaqItem(
        question = "Can I extend my rental period?",
        answer = "Yes! Open 'My Contracts', select your active rental contract, and choose 'Extend Lease'. You will be charged the standard daily or weekly rate for the extended period.",
        category = "Renting"
    ),
    FaqItem(
        question = "What happens if I return the phone late?",
        answer = "A grace period of 3 hours is allowed. Beyond that, standard daily rental rates plus a nominal late penalty fee will apply until the handoff is completed.",
        category = "Renting"
    ),
    FaqItem(
        question = "What identity verification is required?",
        answer = "Renters need to upload a valid government ID (Aadhaar or PAN) and complete a quick selfie check before their first rental to prevent fraud and ensure secure transactions.",
        category = "Verification"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FAQScreen(
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Renting", "Lending", "Payments", "Damages", "Delivery", "Verification")
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    val filteredFaqs = remember(searchQuery, selectedCategory) {
        faqData.filter { faq ->
            val matchesSearch = searchQuery.isBlank() ||
                    faq.question.contains(searchQuery, ignoreCase = true) ||
                    faq.answer.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "All" || faq.category == selectedCategory
            matchesSearch && matchesCategory
        }
    }

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "FAQ & Help Center",
                onBack = onBack
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Search & Header
            Surface(
                color = SurfaceWhite,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Frequently Asked Questions",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Find fast answers to common questions about rentals, payments, and device security.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search questions...", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted)
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LightBg,
                            unfocusedContainerColor = LightBg,
                            focusedBorderColor = BrandBlue,
                            unfocusedBorderColor = BorderLight
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandBlue,
                                    selectedLabelColor = SurfaceWhite,
                                    containerColor = LightBg,
                                    labelColor = TextDark
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedCategory == category,
                                    borderColor = BorderLight,
                                    selectedBorderColor = BrandBlue
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredFaqs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.HelpOutline,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No matching questions found",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Try searching with different keywords or category filter.",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(filteredFaqs) { index, item ->
                        val isExpanded = expandedIndex == index
                        Surface(
                            color = SurfaceWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isExpanded) BrandBlue.copy(alpha = 0.5f) else BorderLight),
                            shadowElevation = if (isExpanded) 2.dp else 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .clickable {
                                        expandedIndex = if (isExpanded) null else index
                                    }
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            color = SoftBluePill,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                item.category,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            item.question,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextDark
                                        )
                                    }
                                    Icon(
                                        if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = TextMuted
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Column {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(color = BorderLight)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            item.answer,
                                            fontSize = 13.sp,
                                            color = Color(0xFF334155),
                                            lineHeight = 19.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
