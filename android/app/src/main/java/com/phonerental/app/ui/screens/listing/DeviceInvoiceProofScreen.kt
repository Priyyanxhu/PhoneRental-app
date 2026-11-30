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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.InvoiceExtractor
import com.phonerental.app.util.LegalDocument
import com.phonerental.app.util.legalSectionsFromMarkdown
import com.phonerental.app.util.resolveLegalPlaceholders
import com.phonerental.app.viewmodel.AuthViewModel
import com.phonerental.app.viewmodel.LegalPageViewModel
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
    onConfirmLease: (imei: String, durationMonths: Int, finalMonthlyRent: Int) -> Unit,
    onNotifications: () -> Unit = {},
    authViewModel: AuthViewModel = hiltViewModel(),
    legalViewModel: LegalPageViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val session by authViewModel.session.collectAsState()
    val legalState by legalViewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        legalViewModel.load("rental-contracts")
    }

    val signerName = session?.fullName?.ifBlank { "Verified Lender" } ?: "Verified Lender"
    val signerUniqueId = session?.uniqueId?.ifBlank { null }
        ?: session?.userId?.let { "PR-USR-${it.take(8).uppercase()}" }
        ?: "PR-USR-VERIFIED"
    val liveContractSections = remember(legalState.content, signerName, signerUniqueId) {
        legalSectionsFromMarkdown(legalState.content)
            .ifEmpty { LegalDocument.CONTRACT.sections }
            .map { (title, body) ->
                title to resolveLegalPlaceholders(
                    text = body,
                    userName = signerName,
                    uniqueId = signerUniqueId,
                    upiId = "Registered UPI VPA"
                )
            }
    }

    // State backed by DeviceDiagnosticsStateHolder to preserve inputs on back/forward navigation
    var imeiNumber by DeviceDiagnosticsStateHolder::imeiNumber
    var hasPackagingBox by DeviceDiagnosticsStateHolder::hasPackagingBox
    var hasOriginalCharger by DeviceDiagnosticsStateHolder::hasOriginalCharger
    var selectedDurationMonths by DeviceDiagnosticsStateHolder::selectedDurationMonths
    var selectedInvoicePdfName by DeviceDiagnosticsStateHolder::selectedInvoicePdfName
    var hasCapturedPhoto by DeviceDiagnosticsStateHolder::hasCapturedPhoto
    var capturedPhotoFile by DeviceDiagnosticsStateHolder::capturedPhotoFile
    var agreementAccepted by DeviceDiagnosticsStateHolder::agreementAccepted
    var capturedInvoiceFile by DeviceDiagnosticsStateHolder::capturedInvoiceFile
    var declaredPurchaseDate by DeviceDiagnosticsStateHolder::declaredPurchaseDate
    var declaredPurchasePrice by DeviceDiagnosticsStateHolder::declaredPurchasePrice
    var showSuccessDialog by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var extractedPurchaseDate by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Calculate age-based discount
    val phoneAgeInMonths = remember { mutableStateOf(0) }
    val discountPercentage = if (phoneAgeInMonths.value < 6) 0 else 30
    val adjustedMonthlyRent = if (discountPercentage > 0) monthlyRent * (1 - discountPercentage / 100.0) else monthlyRent
    val finalMonthlyRent = adjustedMonthlyRent.toDouble()
    val totalLeasePayout = finalMonthlyRent * selectedDurationMonths

    // File pickers
    val docPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "uploaded_invoice.pdf"
            selectedInvoicePdfName = if (fileName.contains(".")) fileName else "$fileName.pdf"
            try {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val ext = if (mime.contains("pdf", ignoreCase = true) || fileName.endsWith(".pdf", ignoreCase = true)) "pdf" else "jpg"
                val file = File(context.cacheDir, "invoice_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                if (file.exists() && file.length() > 0L) {
                    capturedInvoiceFile = file
                    InvoiceExtractor.extractFromFile(file) { result ->
                        extractedPurchaseDate = result.purchaseDate
                        result.purchaseDate?.let { declaredPurchaseDate = it }
                        result.purchasePrice?.let { declaredPurchasePrice = it.toInt().toString() }
                        phoneAgeInMonths.value = InvoiceExtractor.calculatePhoneAgeInMonths(result.purchaseDate)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            try {
                val file = File(context.cacheDir, "bill_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
                capturedPhotoFile = file
                hasCapturedPhoto = true
            } catch (_: Exception) {}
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
                    val isImeiValid = imeiNumber.length == 15
                    val isBoxValid = hasPackagingBox != null
                    val isChargerValid = hasOriginalCharger != null
                    val isProofValid = hasCapturedPhoto || !selectedInvoicePdfName.isNullOrBlank()
                    val isFormComplete = isImeiValid && isBoxValid && isChargerValid && isProofValid

                    Button(
                        onClick = {
                            if (!isFormComplete) {
                                attemptedSubmit = true
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(0)
                                }
                            } else if (agreementAccepted) {
                                onConfirmLease(imeiNumber, selectedDurationMonths, finalMonthlyRent.toInt())
                            }
                        },
                        enabled = agreementAccepted,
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
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // STEP 3 HEADER & PROGRESS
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
            }

            // SECTION 1: ENTER 15-DIGIT IMEI NUMBER
            val imeiError = attemptedSubmit && imeiNumber.length < 15
            Surface(
                color = if (imeiError) Color(0xFFFEF2F2) else SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (imeiError) 1.5.dp else 1.dp,
                    color = if (imeiError) Color(0xFFDC2626) else Color(0xFFE2E8F0)
                ),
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
                            tint = if (imeiError) Color(0xFFDC2626) else Color(0xFF0D9488),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enter 15-Digit IMEI Number ",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (imeiError) Color(0xFFDC2626) else Color(0xFF0F172A)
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

                    if (imeiError) {
                        Text(
                            text = "⚠️ Please enter a valid 15-digit IMEI number",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDC2626)
                        )
                    }

                    // Input Box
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
                            focusedBorderColor = if (imeiError) Color(0xFFDC2626) else Color(0xFF0D9488),
                            unfocusedBorderColor = if (imeiError) Color(0xFFFCA5A5) else Color(0xFF99F6E4)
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
                        singleLine = true
                    )
                }
            }

            // SECTION 2: ACCESSORIES CHECKLIST
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Question 1: Original Packaging Box
                val boxError = attemptedSubmit && hasPackagingBox == null
                Surface(
                    color = if (boxError) Color(0xFFFEF2F2) else SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (boxError) 1.5.dp else 1.dp,
                        color = if (boxError) Color(0xFFDC2626) else Color(0xFFE2E8F0)
                    ),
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
                            color = if (boxError) Color(0xFFDC2626) else Color(0xFF0F172A)
                        )
                        Text(
                            text = "Original factory box with matching IMEI label.",
                            fontSize = 11.sp,
                            color = if (boxError) Color(0xFFB91C1C) else Color(0xFF64748B)
                        )
                        if (boxError) {
                            Text(
                                text = "⚠️ Please select Yes or No to proceed",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            YesNoPillOption(
                                text = "Yes",
                                isSelected = hasPackagingBox == true,
                                modifier = Modifier.weight(1f),
                                onClick = { hasPackagingBox = true }
                            )
                            YesNoPillOption(
                                text = "No",
                                isSelected = hasPackagingBox == false,
                                modifier = Modifier.weight(1f),
                                onClick = { hasPackagingBox = false }
                            )
                        }
                    }
                }

                // Question 2: Original Charger
                val chargerError = attemptedSubmit && hasOriginalCharger == null
                Surface(
                    color = if (chargerError) Color(0xFFFEF2F2) else SurfaceWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (chargerError) 1.5.dp else 1.dp,
                        color = if (chargerError) Color(0xFFDC2626) else Color(0xFFE2E8F0)
                    ),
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
                            color = if (chargerError) Color(0xFFDC2626) else Color(0xFF0F172A)
                        )
                        Text(
                            text = "Original fast charger and power cable.",
                            fontSize = 11.sp,
                            color = if (chargerError) Color(0xFFB91C1C) else Color(0xFF64748B)
                        )
                        if (chargerError) {
                            Text(
                                text = "⚠️ Please select Yes or No to proceed",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            YesNoPillOption(
                                text = "Yes",
                                isSelected = hasOriginalCharger == true,
                                modifier = Modifier.weight(1f),
                                onClick = { hasOriginalCharger = true }
                            )
                            YesNoPillOption(
                                text = "No",
                                isSelected = hasOriginalCharger == false,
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
                        text = "Select for how many months you want to rent this phone (5, 6, 7 or 8 months).",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )

                    // Month Pills Grid (4 cols: 5 mo, 6 mo, 7 mo, 8 mo)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 6, 7, 8).forEach { months ->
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
            val proofError = attemptedSubmit && (!hasCapturedPhoto && selectedInvoicePdfName.isNullOrBlank())
            Surface(
                color = if (proofError) Color(0xFFFEF2F2) else SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (proofError) 1.5.dp else 1.dp,
                    color = if (proofError) Color(0xFFDC2626) else Color(0xFFE2E8F0)
                ),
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
                            tint = if (proofError) Color(0xFFDC2626) else Color(0xFF475569),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Upload Purchase Invoice / Bill Proof ",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (proofError) Color(0xFFDC2626) else Color(0xFF0F172A)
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

                    if (proofError) {
                        Text(
                            text = "⚠️ Please upload invoice PDF or capture live bill photo to proceed",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDC2626)
                        )
                    }

                    // Option 1: PDF Document Upload
                    val hasPdfUploaded = !selectedInvoicePdfName.isNullOrBlank()
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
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
                                        text = if (hasPdfUploaded) "Uploaded: $selectedInvoicePdfName" else "Tap to select invoice PDF from device",
                                        fontSize = 10.5.sp,
                                        fontWeight = if (hasPdfUploaded) FontWeight.Bold else FontWeight.Medium,
                                        color = if (hasPdfUploaded) Color(0xFF1D4ED8) else Color(0xFF64748B)
                                    )
                                }
                            }

                            if (hasPdfUploaded) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Uploaded",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.UploadFile,
                                    contentDescription = "Upload",
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Option 2: Live Camera Capture
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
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
                                        text = if (hasCapturedPhoto) "Photo Captured Successfully" else "Tap to open camera & capture bill photo",
                                        fontSize = 10.5.sp,
                                        color = if (hasCapturedPhoto) Color(0xFF047857) else Color(0xFF64748B),
                                        fontWeight = if (hasCapturedPhoto) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }

                            if (hasCapturedPhoto) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Captured",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Photo File Preview Card (Displayed below camera option when captured)
                    if (capturedPhotoFile != null) {
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(capturedPhotoFile)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Captured Invoice Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = capturedPhotoFile!!.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Bill Photo • ${(capturedPhotoFile!!.length() / 1024)} KB",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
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

                    // Signed Lender Voluntary Declaration Box
                    Surface(
                        color = Color(0xFFF0FDF4),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "SIGNED BY: $signerName  •  UNIQUE ID: $signerUniqueId",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF166534)
                            )
                            Text(
                                text = "I, $signerName (Unique ID: $signerUniqueId), declare that I am legally giving my smartphone ($brand $model • $storage, IMEI: $imeiNumber) on rent voluntarily out of my own free will without any pressure under the ${selectedDurationMonths}-Month Lending Agreement.",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF0F172A),
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // Clause 1
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "1. Mandatory ${selectedDurationMonths}-Month Lease Term:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = liveContractSections.getOrNull(0)?.second
                                ?: "$signerName ($signerUniqueId) agrees to lend their smartphone ($model • $storage, IMEI: $imeiNumber) to PhoneRent for a mandatory ${selectedDurationMonths}-month lock-in period under Section 10A of the Indian IT Act 2000 & Indian Contract Act 1872.",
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
                            append(") credited directly to $signerName's registered payout account on schedule.")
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
                            text = "3. Device Safety, Custody & Original-Address Return:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = liveContractSections.lastOrNull()?.second
                                ?: "App Owner assumes 100% responsibility for safe custody, doorstep verification, and returning the phone to $signerName's original pickup address upon completion of the ${selectedDurationMonths}-month term.",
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
                                text = "I, $signerName ($signerUniqueId), have read, understood, and voluntarily sign & accept this ${selectedDurationMonths}-Month Legal Lending Agreement *",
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
                onConfirmLease(imeiNumber, selectedDurationMonths, finalMonthlyRent.toInt())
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
                        text = "Monthly Rent: ₹${if (discountPercentage > 0) "₹${finalMonthlyRent.toInt()} (after ${discountPercentage}% age discount)" else "₹${monthlyRent.toInt()}"}\nTotal Payout: ₹${totalLeasePayout.toInt()}\nIMEI: $imeiNumber",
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
onConfirmLease(imeiNumber, selectedDurationMonths, finalMonthlyRent.toInt())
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
        color = SurfaceWhite,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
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
                    .border(1.5.dp, if (isSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1), CircleShape)
                    .background(if (isSelected) Color(0xFF0F172A) else Color.White)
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
