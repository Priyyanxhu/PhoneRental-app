package com.phonerental.app.ui.screens.listing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.ui.theme.*

@Composable
fun DeviceDiagnosticsMcqScreen(
    brand: String,
    model: String,
    ram: String,
    storage: String,
    color: String,
    baseRent: Double,
    onBack: () -> Unit,
    onProceedToVerification: (finalRent: Double) -> Unit,
    onNotifications: () -> Unit = {}
) {
    // All 17 Hardware Diagnostic MCQ State Variables
    var isWifiWorking by remember { mutableStateOf("Yes") }
    var isBatteryFaulty by remember { mutableStateOf("No (Battery Healthy)") }
    var isSpeakerWorking by remember { mutableStateOf("Yes (Speaker Loud & Clear)") }
    var isPowerButtonPresent by remember { mutableStateOf("Yes") }
    var isPowerButtonWorking by remember { mutableStateOf("Yes") }
    var areVolumeButtonsWorking by remember { mutableStateOf("Yes") }
    var isChargingPortWorking by remember { mutableStateOf("Yes") }
    var isMicrophoneWorking by remember { mutableStateOf("Yes") }
    var isVibratorWorking by remember { mutableStateOf("Yes") }
    var canReceiveCalls by remember { mutableStateOf("Yes") }
    var isTouchWorking by remember { mutableStateOf("Yes") }
    var isScreenOriginal by remember { mutableStateOf("Yes") }
    var areCamerasWorking by remember { mutableStateOf("Yes") }
    var scratchesCondition by remember { mutableStateOf("Mint / Zero Scratches") }
    var waterDamage by remember { mutableStateOf("No (Never)") }
    var screenReplaced by remember { mutableStateOf("No (Original Screen)") }
    var batteryHealth by remember { mutableStateOf("90-100%") }

    var showRejectionDialog by remember { mutableStateOf(false) }

    // Dynamic 17-Point Qualification Inspector
    val detectedIssues = remember(
        isWifiWorking, isBatteryFaulty, isSpeakerWorking, isPowerButtonPresent,
        isPowerButtonWorking, areVolumeButtonsWorking, isChargingPortWorking,
        isMicrophoneWorking, isVibratorWorking, canReceiveCalls, isTouchWorking,
        isScreenOriginal, areCamerasWorking, scratchesCondition, waterDamage,
        screenReplaced, batteryHealth
    ) {
        val list = mutableListOf<String>()
        if (isWifiWorking == "No") list.add("WiFi Connectivity Faulty")
        if (isBatteryFaulty.startsWith("Yes")) list.add("Battery is Faulty / Draining Excessively")
        if (isSpeakerWorking.startsWith("No")) list.add("Main Speaker Audio Muffled or Faulty")
        if (isPowerButtonPresent == "No") list.add("Power Button Missing from Phone")
        if (isPowerButtonWorking == "No") list.add("Power Button Not Working / Stuck")
        if (areVolumeButtonsWorking == "No") list.add("Volume Up/Down Buttons Faulty")
        if (isChargingPortWorking == "No") list.add("Charging Port Damaged or Loose")
        if (isMicrophoneWorking == "No") list.add("Microphone Voice Clarity Faulty")
        if (isVibratorWorking == "No") list.add("Vibration Haptic Motor Faulty")
        if (canReceiveCalls == "No") list.add("Cellular SIM / Network Calls Not Working")
        if (isTouchWorking == "No") list.add("Touch Screen Responsiveness Defect")
        if (isScreenOriginal == "No") list.add("Screen is Not Original OEM Factory Display")
        if (areCamerasWorking == "No") list.add("Front or Back Camera is Not Working")
        if (scratchesCondition.contains("Dents", ignoreCase = true) || scratchesCondition.contains("Marks", ignoreCase = true)) {
            list.add("Physical Body Has Visible Dents / Marks")
        } else if (scratchesCondition.contains("Minor", ignoreCase = true)) {
            list.add("Physical Body Has Visible Micro-Scratches")
        }
        if (waterDamage.startsWith("Yes")) list.add("Water / Liquid Damage Reported")
        if (screenReplaced.startsWith("Yes")) list.add("Screen Has Been Replaced (Not Original)")
        if (batteryHealth == "Below 80%") list.add("Battery Health Below 80%")
        list
    }

    val passedCount = (17 - detectedIssues.size).coerceAtLeast(0)
    val finalRent = baseRent
    val totalLease = finalRent * 5

    Scaffold(
        topBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "Hardware Diagnostics",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onNotifications),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(22.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = {
                            if (detectedIssues.isNotEmpty()) {
                                showRejectionDialog = true
                            } else {
                                onProceedToVerification(finalRent)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00BFA5)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Continue to Invoice & IMEI Proof",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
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
            // STEP 2 INDICATOR
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step 2 of 3: 17-Point Hardware Diagnostics",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB)
                    )

                    Surface(
                        color = Color(0xFFEFF6FF),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "2 / 3",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Progress Bar (66% filled)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFE2E8F0))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.66f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF2563EB))
                    )
                }
            }

            // SELECTED DEVICE SUMMARY CARD
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE6FFFA)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Smartphone,
                            contentDescription = null,
                            tint = Color(0xFF00BFA5),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$model • $storage",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$ram RAM • $storage Storage • $color",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }

                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // HEADING
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Hardware MCQ Diagnostics",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Answer all 17 hardware diagnostic checks honestly to qualify for guaranteed monthly lease payouts.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B),
                    lineHeight = 17.sp
                )
            }

            // 1. WiFi Working
            DiagnosticMcqGroup(
                title = "1. Is WiFi working properly?",
                subtitle = "Check wireless network connectivity and signal reception.",
                options = listOf("Yes", "No"),
                selectedOption = isWifiWorking,
                onSelectOption = { isWifiWorking = it },
                sideBySide = true
            )

            // 2. Battery Faulty
            DiagnosticMcqGroup(
                title = "2. Is the battery faulty or draining excessively?",
                subtitle = "Check battery backup performance and charging stability.",
                options = listOf("No (Battery Healthy)", "Yes (Faulty Battery)"),
                selectedOption = isBatteryFaulty,
                onSelectOption = { isBatteryFaulty = it }
            )

            // 3. Main Speaker Working
            DiagnosticMcqGroup(
                title = "3. Is the main speaker working loud and clear?",
                subtitle = "Check media and ringtone audio clarity.",
                options = listOf("Yes (Speaker Loud & Clear)", "No (Muffled/Faulty)"),
                selectedOption = isSpeakerWorking,
                onSelectOption = { isSpeakerWorking = it }
            )

            // 4. Power Button Present
            DiagnosticMcqGroup(
                title = "4. Is the Power Button present on the phone?",
                subtitle = "Check physical side power key presence.",
                options = listOf("Yes", "No"),
                selectedOption = isPowerButtonPresent,
                onSelectOption = { isPowerButtonPresent = it },
                sideBySide = true
            )

            // 5. Power Button Working
            DiagnosticMcqGroup(
                title = "5. Is the Power Button working and clicky?",
                subtitle = "Check if power key locks/unlocks display normally.",
                options = listOf("Yes", "No"),
                selectedOption = isPowerButtonWorking,
                onSelectOption = { isPowerButtonWorking = it },
                sideBySide = true
            )

            // 6. Volume Buttons Working
            DiagnosticMcqGroup(
                title = "6. Are the Volume Up & Down buttons working?",
                subtitle = "Check physical volume adjustment controls.",
                options = listOf("Yes", "No"),
                selectedOption = areVolumeButtonsWorking,
                onSelectOption = { areVolumeButtonsWorking = it },
                sideBySide = true
            )

            // 7. Charging Port Working
            DiagnosticMcqGroup(
                title = "7. Is the charging port working properly?",
                subtitle = "Check USB/Type-C/Lightning cable connection stability.",
                options = listOf("Yes", "No"),
                selectedOption = isChargingPortWorking,
                onSelectOption = { isChargingPortWorking = it },
                sideBySide = true
            )

            // 8. Microphone Working
            DiagnosticMcqGroup(
                title = "8. Is the microphone working clearly?",
                subtitle = "Check voice recording and call mic clarity.",
                options = listOf("Yes", "No"),
                selectedOption = isMicrophoneWorking,
                onSelectOption = { isMicrophoneWorking = it },
                sideBySide = true
            )

            // 9. Vibration Motor Working
            DiagnosticMcqGroup(
                title = "9. Is the vibration motor working?",
                subtitle = "Check haptic feedback vibration for calls and notifications.",
                options = listOf("Yes", "No"),
                selectedOption = isVibratorWorking,
                onSelectOption = { isVibratorWorking = it },
                sideBySide = true
            )

            // 10. Make and Receive Calls
            DiagnosticMcqGroup(
                title = "10. Are you able to make and receive calls?",
                subtitle = "Check your device for cellular network connectivity issues.",
                options = listOf("Yes", "No"),
                selectedOption = canReceiveCalls,
                onSelectOption = { canReceiveCalls = it },
                sideBySide = true
            )

            // 11. Touch Screen Working
            DiagnosticMcqGroup(
                title = "11. Is your device's touch screen working properly?",
                subtitle = "Check the touch screen functionality of your phone.",
                options = listOf("Yes", "No"),
                selectedOption = isTouchWorking,
                onSelectOption = { isTouchWorking = it },
                sideBySide = true
            )

            // 12. Screen Original
            DiagnosticMcqGroup(
                title = "12. Is your phone's screen original?",
                subtitle = "Pick 'Yes' if screen was never changed or was changed by authorized service center.",
                options = listOf("Yes", "No"),
                selectedOption = isScreenOriginal,
                onSelectOption = { isScreenOriginal = it },
                sideBySide = true
            )

            // 13. Front & Back Cameras Working
            DiagnosticMcqGroup(
                title = "13. Are both Front and Back cameras working properly?",
                subtitle = "Check both camera lenses for photo, video clarity & focus.",
                options = listOf("Yes", "No"),
                selectedOption = areCamerasWorking,
                onSelectOption = { areCamerasWorking = it },
                sideBySide = true
            )

            // 14. Scratches & Dents
            DiagnosticMcqGroup(
                title = "14. Does your phone have any scratches or dents?",
                subtitle = "Inspect physical chassis and glass condition.",
                options = listOf("Mint / Zero Scratches", "Minor Micro-Scratches", "Visible Dents / Marks"),
                selectedOption = scratchesCondition,
                onSelectOption = { scratchesCondition = it }
            )

            // 15. Water Damage
            DiagnosticMcqGroup(
                title = "15. Has the phone ever had water damage?",
                subtitle = "Check for liquid damage indicators or corrosion.",
                options = listOf("No (Never)", "Yes (Water Damaged)"),
                selectedOption = waterDamage,
                onSelectOption = { waterDamage = it }
            )

            // 16. Screen Replacement
            DiagnosticMcqGroup(
                title = "16. Has the screen ever been replaced?",
                subtitle = "Original OEM display only accepted.",
                options = listOf("No (Original Screen)", "Yes (Replaced)"),
                selectedOption = screenReplaced,
                onSelectOption = { screenReplaced = it }
            )

            // 17. Battery Health Percentage
            DiagnosticMcqGroup(
                title = "17. What is the battery health percentage?",
                subtitle = "Check in Settings > Battery.",
                options = listOf("90-100%", "80-89%", "Below 80%"),
                selectedOption = batteryHealth,
                onSelectOption = { batteryHealth = it }
            )

            // DYNAMIC 17-POINT PAYOUT & DIAGNOSTIC SUMMARY CARD
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (detectedIssues.isEmpty()) Color(0xFFE2E8F0) else Danger.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Diagnostic Score ($passedCount/17)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (detectedIssues.isEmpty()) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (detectedIssues.isEmpty()) Color(0xFF00BFA5) else Danger,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (detectedIssues.isEmpty()) "Grade A+ Certified" else "${detectedIssues.size} Issue(s) Found",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (detectedIssues.isEmpty()) Color(0xFF00BFA5) else Danger
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFF1F5F9))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NET MONTHLY PAYOUT TO YOU",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00BFA5),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "₹${finalRent.toInt()}",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = " / month",
                                    fontSize = 13.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "5-Month Total Lease",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${totalLease.toInt()}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // REJECTION DIALOG (Triggered if any of the 17 hardware diagnostic checks fail)
    if (showRejectionDialog) {
        AlertDialog(
            onDismissRequest = { showRejectionDialog = false },
            icon = {
                Icon(
                    Icons.Default.Cancel,
                    contentDescription = null,
                    tint = Danger,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    "❌ Device Not Eligible for Lease",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Hum aapka phone 5-month lease par nahi le payenge kyunki aapne bataya ki isme niche di gayi samasya hai:",
                        fontSize = 12.5.sp,
                        color = Color(0xFF475569),
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Danger.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Danger.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            detectedIssues.forEach { issue ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("• ", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Danger)
                                    Text(issue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Danger)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "PhoneRent sirf 100% original, working aur pristine condition waale smartphones ko hi guaranteed lease payouts ke liye accept karta hai.",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        lineHeight = 15.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRejectionDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Danger)
                ) {
                    Text("Got It • Go Back", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRejectionDialog = false }) {
                    Text("Re-check Answers", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun DiagnosticMcqGroup(
    title: String,
    subtitle: String,
    options: List<String>,
    selectedOption: String,
    onSelectOption: (String) -> Unit,
    sideBySide: Boolean = false
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF64748B)
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (sideBySide && options.size == 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    options.forEach { option ->
                        DiagnosticOptionTile(
                            option = option,
                            isSelected = option == selectedOption,
                            onClick = { onSelectOption(option) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { option ->
                        DiagnosticOptionTile(
                            option = option,
                            isSelected = option == selectedOption,
                            onClick = { onSelectOption(option) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticOptionTile(
    option: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) Color(0xFFF8FAFC) else SurfaceWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Radio circle
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 5.dp else 1.5.dp,
                        color = if (isSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1),
                        shape = CircleShape
                    )
                    .background(Color.White)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = option,
                fontSize = 13.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = Color(0xFF0F172A)
            )
        }
    }
}
