package com.phonerental.app.ui.screens.support

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.ui.components.DetailTopBar
import com.phonerental.app.ui.navigation.Routes
import com.phonerental.app.ui.theme.*

data class FaqItem(
    val question: String,
    val answer: String,
    val category: String
)

private val defaultFaqData = listOf(
    // 1. Renting
    FaqItem(
        question = "How does renting a phone work on PhoneRent?",
        answer = "Browse 180+ smartphones across Samsung, Apple, OnePlus, Google, Xiaomi, Vivo, etc. Select your desired rental tenure (3, 7, 15, or 30+ days), complete instant digital KYC verification, and pay the first rental cycle + refundable security deposit. Your phone will be delivered securely to your doorstep.",
        category = "Renting"
    ),
    FaqItem(
        question = "Can I extend my active phone rental period?",
        answer = "Yes! Open 'My Contracts' in the app, select your active rental contract, and tap 'Extend Lease'. Daily rates are adjusted automatically without having to return and re-rent.",
        category = "Renting"
    ),
    FaqItem(
        question = "What happens if I return the phone late?",
        answer = "A grace period of 3 hours is included with every rental. After that, standard daily rental rates plus a nominal late fee will apply until device pickup or handover is verified.",
        category = "Renting"
    ),
    FaqItem(
        question = "Can I permanently buy the phone I am renting (Rent-to-Own)?",
        answer = "Yes! You can choose the Rent-to-Own buyout option anytime. 70% of your paid rental amount is deducted directly from the final device market purchase price.",
        category = "Renting"
    ),

    // 2. Payments & Deposits
    FaqItem(
        question = "Is the security deposit 100% refundable?",
        answer = "Yes, 100% refundable! Your deposit is held securely in an RBI-compliant escrow account during the rental duration. Once the phone is picked up and passes the diagnostic inspection, the full amount is credited back to your linked bank account or UPI within 24 to 48 hours.",
        category = "Payments"
    ),
    FaqItem(
        question = "What payment methods are supported on PhoneRent?",
        answer = "We support all major payment methods including UPI (Google Pay, PhonePe, Paytm, BHIM), Debit & Credit Cards (Visa, Mastercard, RuPay), and Net Banking.",
        category = "Payments"
    ),
    FaqItem(
        question = "When do lenders receive their rental earnings payouts?",
        answer = "Lender earnings are credited directly to your primary verified UPI ID on the 5th of each calendar month or within 3 business days following the completion of each rental cycle.",
        category = "Payments"
    ),

    // 3. Damages & Protection
    FaqItem(
        question = "What if the phone gets damaged during my rental?",
        answer = "All rentals include standard PhoneRent Shield protection. Normal cosmetic wear & tear is 100% covered. In case of accidental drops or liquid spills, transparent pre-fixed repair rate cards apply, covered up to 80% under standard protection.",
        category = "Damages"
    ),
    FaqItem(
        question = "What happens in case of theft or total loss?",
        answer = "If the device is stolen or lost, immediately report it via the Complaints Desk in the app and file an official police FIR within 24 hours to initiate insurance claim processing.",
        category = "Damages"
    ),
    FaqItem(
        question = "Is the rented device certified and sanitized?",
        answer = "Yes! Every device undergoes our rigorous 28-point diagnostic hardware audit, battery health check, camera & sensor testing, and medical-grade sanitization before being packaged.",
        category = "Damages"
    ),

    // 4. Lending (Phone Owners)
    FaqItem(
        question = "How do I list my phone to earn passive income as a lender?",
        answer = "Tap 'List Phone' from the home screen or lender dashboard. Provide details (Brand, Model, RAM/Storage, photos, original box IMEI evidence, and purchase bill). Once approved by our audit team, your device goes live to start earning monthly rent.",
        category = "Lending"
    ),
    FaqItem(
        question = "Is my phone safe when rented out to other users?",
        answer = "Yes! Renters must complete strict biometric KYC verification (Aadhaar & PAN), pay a security deposit into escrow, and sign a legally binding digital rental agreement. All devices are tracked and covered by PhoneRent guarantee.",
        category = "Lending"
    ),
    FaqItem(
        question = "What condition does my phone need to be in to qualify for listing?",
        answer = "Devices must be in good working condition with clean displays, battery health above 80%, fully functional cameras and sensors, clean IMEI (not blacklisted), and valid proof of purchase.",
        category = "Lending"
    ),

    // 5. Delivery & Logistics
    FaqItem(
        question = "How does doorstep delivery and pickup work?",
        answer = "We partner with certified courier services including Shiprocket, BlueDart, and Delhivery. Deliveries and returns are fully tracked with OTP-authenticated handovers to ensure safe transit.",
        category = "Delivery"
    ),
    FaqItem(
        question = "How long does phone delivery take?",
        answer = "For metro cities, delivery is completed within 24 hours (same-day or next-day). For Tier 2 and Tier 3 locations, delivery typically takes 2 to 3 business days.",
        category = "Delivery"
    ),

    // 6. Verification & KYC
    FaqItem(
        question = "What documents are required for KYC verification?",
        answer = "Renters need a valid Government-issued Photo ID (Aadhaar Card, PAN Card, or Passport) and a quick real-time selfie liveness check. Verification is automated and takes less than 2 minutes.",
        category = "Verification"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FAQScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Renting", "Payments", "Damages", "Lending", "Delivery", "Verification")
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    val filteredFaqs = remember(searchQuery, selectedCategory) {
        defaultFaqData.filter { faq ->
            val matchesSearch = searchQuery.isBlank() ||
                    faq.question.contains(searchQuery, ignoreCase = true) ||
                    faq.answer.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "All" || faq.category.equals(selectedCategory, ignoreCase = true)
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
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "How can we help you today?",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search question, keyword, or topic...", fontSize = 13.5.sp, color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlue,
                            unfocusedBorderColor = BorderLight,
                            focusedContainerColor = LightBg,
                            unfocusedContainerColor = LightBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Categories Horizontal Scroll
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val isSelected = selectedCategory == category
                            val count = if (category == "All") defaultFaqData.size else defaultFaqData.count { it.category.equals(category, ignoreCase = true) }
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategory = category },
                                label = {
                                    Text(
                                        "$category ($count)",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = SurfaceWhite,
                                    labelColor = TextMuted
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) BrandBlue else BorderLight
                                )
                            )
                        }
                    }
                }
            }

            // FAQ Questions List
            if (filteredFaqs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.HelpOutline,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = TextMuted
                        )
                        Text(
                            "No matching questions found",
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            fontSize = 16.sp
                        )
                        Text(
                            "Try searching with different keywords or check out the Complaints Desk below.",
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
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

                    // Bottom Banner: Still have an unresolved issue? -> File a Complaint
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = SurfaceWhite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(Routes.COMPLAINTS) }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFEF2F2)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.GppBad,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Didn't find your answer?",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "File an official dispute on Complaints Desk.",
                                        fontSize = 11.5.sp,
                                        color = TextMuted
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
