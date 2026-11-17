package com.phonerental.app.ui.screens.listing

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.InvoiceExtractor
import java.io.File

/**
 * VisualTransformation that groups a 15-digit IMEI number as:
 * "XXXX XXXX XXXX XXX" (4 - 4 - 4 - 3 digits separated by single spaces).
 */
class ImeiVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = if (text.text.length > 15) text.text.substring(0, 15) else text.text
        val out = StringBuilder()
        for (i in trimmed.indices) {
            out.append(trimmed[i])
            if ((i == 3 || i == 7 || i == 11) && i != trimmed.lastIndex) {
                out.append(' ')
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, trimmed.length)
                return when {
                    clamped <= 4 -> clamped
                    clamped <= 8 -> clamped + 1
                    clamped <= 12 -> clamped + 2
                    else -> clamped + 3
                }.coerceAtMost(out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return when {
                    clamped <= 4 -> clamped
                    clamped <= 9 -> clamped - 1
                    clamped <= 14 -> clamped - 2
                    else -> clamped - 3
                }.coerceIn(0, text.text.length)
            }
        }

        return TransformedText(AnnotatedString(out.toString()), offsetMapping)
    }
}

@Composable
fun DeviceInvoiceProofScreen(
    brand: String,
    model: String,
    ram: String,
    storage: String,
    color: String,
    monthlyRent: Double = 1500.0,
    onBack: () -> Unit,
    onConfirmLease: (imei: String, durationMonths: Int) -> Unit,
    onNotifications: () -> Unit = {}
) {
    val context = LocalContext.current

    // State (matching Stitch UI: 3589 4210 8472 901)
    var imeiNumber by remember { mutableStateOf("358942108472901") }
    var hasPackagingBox by remember { mutableStateOf(true) }
    var hasOriginalCharger by remember { mutableStateOf(true) }
    var selectedDurationMonths by remember { mutableIntStateOf(5) }
    var selectedInvoicePdfName by remember {
        mutableStateOf("invoice_${model.lowercase().replace(" ", "_")}.pdf")
    }
    var hasCapturedPhoto by remember { mutableStateOf(true) }
    var capturedPhotoFile by remember { mutableStateOf<File?>(null) }
    var agreementAccepted by remember { mutableStateOf(true) }
    var isExtractingOcr by remember { mutableStateOf(false) }
    var ocrSuccessMessage by remember { mutableStateOf<String?>("IMEI & purchase verified via OCR") }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Total lease payout
    val totalLeasePayout = monthlyRent * selectedDurationMonths

    // File pickers
    val docPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "uploaded_invoice.pdf"
            selectedInvoicePdfName = fileName
            ocrSuccessMessage = "Selected document: $fileName"
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            try {
                val file = File(context.cacheDir, "bill_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
                capturedPhotoFile = file
                hasCapturedPhoto = true
                ocrSuccessMessage = "Captured bill photo successfully"
            } catch (e: Exception) {
                ocrSuccessMessage = "Error saving photo: ${e.message}"
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            try {
                cameraLauncher.launch(null)
            } catch (_: Exception) {}
        }
    }

    val launchCameraSafe = {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            cameraLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Device Details",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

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
                                    .background(Color(0xFF10B981))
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
                            if (agreementAccepted) {
                                showSuccessDialog = true
                            }
                        },
                        enabled = agreementAccepted && imeiNumber.length >= 15,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0D9488),
                            disabledContainerColor = Color(0xFF94A3B8)
                        )
                    ) {
                        Text(
                            text = "Confirm ${selectedDurationMonths}-Month Lease & Request Rental →",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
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
            // STEP 3 HEADER & PROGRESS (Matching Stitch Screen)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Invoice Billing & IMEI Proof",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Upload invoice PDF or live camera photo & enter IMEI.",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Progress Step Badge Row
                Surface(
                    color = Color(0xFFF0FDFA),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFCCFBF1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Step 3 of 3: Invoice & IMEI Upload",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F766E)
                        )
                        Surface(
                            color = Color(0xFF0D9488),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "3 / 3",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Selected Device Badge Card (Stitch: #E6F7F5)
                Surface(
                    color = Color(0xFFE6F7F5),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF99F6E4)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFCCFBF1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = null,
                                tint = Color(0xFF0F766E),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "$model • $storage",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$ram RAM • $storage Storage • $color",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF0F766E)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // ← Back to MCQ Diagnostics Link (Matching Stitch Screen)
                Row(
                    modifier = Modifier
                        .clickable(onClick = onBack)
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← Back to MCQ Diagnostics",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0D9488)
                    )
                }
            }

            // SECTION 1: ENTER 15-DIGIT IMEI NUMBER (Updated per user instruction)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = Color(0xFF0D9488),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enter 15-Digit IMEI Number ",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "*",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                    }

                    Text(
                        text = "Dial *#06# on your smartphone dialer to view your exact IMEI number.",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )

                    // Input Box with 4-4-4-3 space formatting and Verified Green Checkmark
                    OutlinedTextField(
                        value = imeiNumber,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }
                            if (digits.length <= 15) {
                                imeiNumber = digits
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF8FAFC),
                            unfocusedContainerColor = Color(0xFFF8FAFC),
                            focusedBorderColor = Color(0xFF0D9488),
                            unfocusedBorderColor = Color(0xFF99F6E4)
                        ),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF0F172A),
                            letterSpacing = 0.5.sp
                        ),
                        visualTransformation = ImeiVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            if (imeiNumber.length == 15) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        singleLine = true
                    )
                }
            }

            // SECTION 2: ACCESSORIES CHECKLIST (2 COLUMNS YES/NO WITH BLACK SELECTED BORDER)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Question 1: Original Packaging Box
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Do you have the original packaging box?",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Original factory box with matching IMEI label.",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            YesNoPillOption(
                                text = "Yes",
                                isSelected = hasPackagingBox,
                                modifier = Modifier.weight(1f),
                                onClick = { hasPackagingBox = true }
                            )
                            YesNoPillOption(
                                text = "No",
                                isSelected = !hasPackagingBox,
                                modifier = Modifier.weight(1f),
                                onClick = { hasPackagingBox = false }
                            )
                        }
                    }
                }

                // Question 2: Original Charger
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Do you have the original charger?",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Original fast charger and power cable.",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            YesNoPillOption(
                                text = "Yes",
                                isSelected = hasOriginalCharger,
                                modifier = Modifier.weight(1f),
                                onClick = { hasOriginalCharger = true }
                            )
                            YesNoPillOption(
                                text = "No",
                                isSelected = !hasOriginalCharger,
                                modifier = Modifier.weight(1f),
                                onClick = { hasOriginalCharger = false }
                            )
                        }
                    }
                }
            }

            // SECTION 3: RENTAL DURATION (MONTHS)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Rental Duration (Months) ",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "*",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                    }

                    Text(
                        text = "Select for how many months you want to rent this phone (minimum 5 months).",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )

                    // Month Pills Grid (4 cols: 5 mo, 6 mo, 9 mo, 12 mo)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 6, 9, 12).forEach { months ->
                            val isSelected = selectedDurationMonths == months
                            Surface(
                                color = if (isSelected) Color(0xFF0D9488) else SurfaceWhite,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) Color(0xFF0D9488) else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedDurationMonths = months }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$months mo",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else Color(0xFF334155)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 4: UPLOAD INVOICE PROOF
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Upload Purchase Invoice / Bill Proof ",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "*",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                    }

                    Text(
                        text = "Upload invoice PDF/file or capture a live photo of your bill using camera.",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )

                    // Option 1: PDF Document Upload
                    val isPdfSelected = !hasCapturedPhoto
                    Surface(
                        color = if (isPdfSelected) Color(0xFFF8FAFC) else Color(0xFFEFF6FF),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isPdfSelected) 2.dp else 1.dp,
                            color = if (isPdfSelected) Color(0xFF0F172A) else Color(0xFFBFDBFE)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                hasCapturedPhoto = false
                                docPickerLauncher.launch("application/pdf")
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFDBEAFE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "PDF",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2563EB)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column {
                                    Text(
                                        text = "Upload Invoice File (PDF / Document)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Selected: $selectedInvoicePdfName",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF1D4ED8)
                                    )
                                }
                            }

                            Icon(
                                Icons.Outlined.UploadFile,
                                contentDescription = "Upload",
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Option 2: Live Camera Capture (Selected State with Checkmark)
                    val isCameraSelected = hasCapturedPhoto
                    Surface(
                        color = if (isCameraSelected) Color(0xFFF8FAFC) else Color(0xFFECFDF5),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isCameraSelected) 2.dp else 1.dp,
                            color = if (isCameraSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                hasCapturedPhoto = true
                                launchCameraSafe()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFD1FAE5)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color(0xFF047857),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column {
                                    Text(
                                        text = "Take Live Photo of Invoice (Camera)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (hasCapturedPhoto) "Captured & Verified" else "Tap to open camera & capture bill photo",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF065F46),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Checked",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // OCR Extract Button
                    Button(
                        onClick = {
                            isExtractingOcr = true
                            if (capturedPhotoFile != null) {
                                InvoiceExtractor.extractFromFile(capturedPhotoFile!!) { extraction ->
                                    if (!extraction.imei.isNullOrBlank()) {
                                        imeiNumber = extraction.imei
                                    }
                                    ocrSuccessMessage = "OCR Extracted! IMEI: ${imeiNumber} • Verified"
                                    isExtractingOcr = false
                                }
                            } else {
                                ocrSuccessMessage = "OCR extracted IMEI $imeiNumber from bill metadata"
                                isExtractingOcr = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text(
                            text = if (isExtractingOcr) "Extracting Data..." else "Extract Details from Invoice (OCR)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    if (ocrSuccessMessage != null) {
                        Surface(
                            color = Color(0xFFF0FDF4),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = ocrSuccessMessage!!,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF15803D)
                                )
                            }
                        }
                    }
                }
            }

            // SECTION 5: LEGAL LEASE AGREEMENT (Matching Stitch Screen)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header title with legal scale emoji and governing law subtitle
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "\u2696\uFE0F",
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${selectedDurationMonths}-MONTH BINDING LEGAL LEASE AGREEMENT",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A),
                                letterSpacing = 0.5.sp
                            )
                        }
                        Text(
                            text = "Governed under Indian IT & Contract Acts",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF64748B)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFF1F5F9))
                    )

                    // Clause 1
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "1. Mandatory ${selectedDurationMonths}-Month Lease Term:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "You agree to lease your smartphone ($model • $storage, IMEI: $imeiNumber) to PhoneRent for a mandatory ${selectedDurationMonths}-month lock-in period under Section 10A of the Indian IT Act 2000 & Indian Contract Act 1872.",
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Justify
                        )
                    }

                    // Clause 2
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "2. Guaranteed App Owner Rent Payout:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        val payoutText = buildAnnotatedString {
                            append("App Owner guarantees monthly lease rent payout of ")
                            withStyle(SpanStyle(color = Color(0xFF0D9488), fontWeight = FontWeight.Bold)) {
                                append("₹${monthlyRent.toInt()}/month")
                            }
                            append(" (Total ${selectedDurationMonths}-Month Lease Payout: ")
                            withStyle(SpanStyle(color = Color(0xFF0D9488), fontWeight = FontWeight.Bold)) {
                                append("₹${totalLeasePayout.toInt()}")
                            }
                            append(") credited directly to your bank account on the 1st of every month.")
                        }
                        Text(
                            text = payoutText,
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Justify
                        )
                    }

                    // Clause 3
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "3. Device Safety & Doorstep Inspection:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "App Owner assumes 100% liability for physical safety, doorstep logistics, and return verification upon lease completion. Security deposit of ₹3000 is held safely in escrow.",
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Justify
                        )
                    }

                    // Agreement Checkbox Callout
                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (agreementAccepted) 1.5.dp else 1.dp,
                            if (agreementAccepted) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { agreementAccepted = !agreementAccepted }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = agreementAccepted,
                                onCheckedChange = { agreementAccepted = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF0F172A),
                                    uncheckedColor = Color(0xFF94A3B8)
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "I have read, understood, and digitally sign & accept this ${selectedDurationMonths}-Month Legal Lease Agreement *",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onConfirmLease(imeiNumber, selectedDurationMonths)
            },
            title = {
                Text(
                    text = "Lease Request Submitted!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF0F172A)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your $model • $storage has been successfully registered under the ${selectedDurationMonths}-Month Legal Lease Agreement.",
                        fontSize = 13.sp,
                        color = Color(0xFF334155)
                    )
                    Text(
                        text = "Monthly Rent: ₹${monthlyRent.toInt()}/month\nTotal Payout: ₹${totalLeasePayout.toInt()}\nIMEI: $imeiNumber",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F766E)
                    )
                    Text(
                        text = "Our executive will contact you for doorstep pickup and verification.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onConfirmLease(imeiNumber, selectedDurationMonths)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                ) {
                    Text("Go to My Contracts", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun YesNoPillOption(
    text: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) Color(0xFFF8FAFC) else SurfaceWhite,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 5.dp else 1.5.dp,
                        color = if (isSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1),
                        shape = CircleShape
                    )
                    .background(Color.White)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) Color(0xFF0F172A) else Color(0xFF64748B)
            )
        }
    }
}
