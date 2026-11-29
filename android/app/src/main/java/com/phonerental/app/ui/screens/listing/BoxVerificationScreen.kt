package com.phonerental.app.ui.screens.listing

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.core.content.ContextCompat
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.InvoiceExtractor
import com.phonerental.app.viewmodel.ListingViewModel
import java.io.File

@Composable
fun BoxVerificationScreen(
    listingId: String,
    onDone: () -> Unit,
    viewModel: ListingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var boxPhoto by remember { mutableStateOf<File?>(null) }
    var scannedImei by remember { mutableStateOf<String?>(null) }
    var scanNote by remember { mutableStateOf<String?>(null) }
    var scanRunning by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showGuide by remember { mutableStateOf(false) }

    fun runScan(file: File) {
        scanRunning = true
        scanNote = null
        scannedImei = null
        InvoiceExtractor.extractFromFile(file) { extracted ->
            scannedImei = extracted.imei
            scanNote = when {
                extracted.imei != null -> "IMEI detected from box label"
                else -> "No IMEI found — retake with the label in focus"
            }
            scanRunning = false
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            try {
                val file = File(context.cacheDir, "box_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
                boxPhoto = file
                runScan(file)
                localError = null
            } catch (e: Exception) {
                localError = "Unable to save captured photo: ${e.message}"
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            try {
                cameraLauncher.launch(null)
            } catch (e: Exception) {
                localError = "No camera app available. Please pick a photo from Gallery."
            }
        } else {
            localError = "Camera permission is required to capture box photo. You can also select from Gallery."
        }
    }

    val launchCameraSafe = {
        localError = null
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            try {
                cameraLauncher.launch(null)
            } catch (e: Exception) {
                localError = "Camera unavailable on this device. Please select a photo from Gallery."
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val file = File(context.cacheDir, "box_gallery_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                if (file.exists() && file.length() > 0) {
                    boxPhoto = file
                    runScan(file)
                    localError = null
                } else {
                    localError = "Could not read selected image."
                }
            } catch (e: Exception) {
                localError = "Failed to load image from gallery: ${e.message}"
            }
        }
    }

    LaunchedEffect(state.message) {
        if (state.message != null && boxPhoto != null) {
            onDone()
        }
    }

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Device Detail",
                onBack = onDone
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
            // Badges row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                        Text("Mandatory Protocol", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(SuccessGreen))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Live Escrow Validator", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text("Verify Device Authenticity", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextDark)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "To protect renters and eliminate illicit inventory, an original factory box photo matching internal hardware identifiers is legally required for peer escrow approval.",
                fontSize = 12.sp,
                color = TextMuted,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Unique User & Parcel Identification Card (To be placed on physical parcel)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, NavyBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delivery Packet Identification Tag", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = AlertLight) {
                            Text("Print/Paste on Box", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AlertDark, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("UNIQUE USER ID", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Text("PR-USR-${listingId.take(6).uppercase()}", fontSize = 15.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PARCEL TRACKING TAG", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Text("PR-PKT-${listingId.takeLast(6).uppercase()}", fontSize = 15.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "This Unique User ID & Parcel Tag must be printed/pasted on the shipping packet. Once delivered to app owner, quality check will be conducted. 1st month rent is paid upon approval; if rejected, reverse pickup returns your phone.",
                            fontSize = 10.5.sp,
                            color = SoftBlueText,
                            lineHeight = 14.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Camera Viewfinder Box (Dark Surface)
            Surface(
                color = Color(0xFF0F172A),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Top row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(SuccessGreen))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI OCR Active", color = SurfaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.FlashOn, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(20.dp))
                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Viewfinder reticle in center
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .border(1.5.dp, Color(0xFF2DD4BF), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // Barcode icon representation
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    repeat(16) { i ->
                                        Box(
                                            modifier = Modifier
                                                .width(if (i % 3 == 0) 4.dp else 2.dp)
                                                .height(36.dp)
                                                .background(Color.White.copy(alpha = 0.6f))
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "[ Align Barcode & IMEI Label Here ]",
                                    color = Color(0xFF2DD4BF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Bottom helper text
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Hold steady • Auto-detecting sticker text",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Capture Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Guide
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(role = Role.Button) { showGuide = true }
                        .semantics { contentDescription = "Camera framing guide" }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                            .border(1.dp, BorderLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = TextDark, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Guide", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                }

                // Shutter Camera Button
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(NavyBlue)
                        .clickable(role = Role.Button) { launchCameraSafe() }
                        .semantics { contentDescription = "Capture box photo" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = "Capture",
                        tint = SurfaceWhite,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Gallery
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(role = Role.Button) { galleryLauncher.launch("image/*") }
                        .semantics { contentDescription = "Choose box photo from gallery" }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                            .border(1.dp, BorderLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, tint = TextDark, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Gallery", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Choose existing photo link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { galleryLauncher.launch("image/*") }
                    .semantics { contentDescription = "Choose existing box photo from gallery" }
                    .heightIn(min = 44.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Choose existing photo from Gallery", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrandBlue)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // OCR Extraction Preview Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("OCR Extraction Preview", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                scanRunning -> SoftBluePill
                                scannedImei != null -> SuccessBadgeBg
                                boxPhoto == null -> LightBg
                                else -> AlertLight
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    when {
                                        scanRunning -> Icons.Outlined.Schedule
                                        scannedImei != null -> Icons.Default.Check
                                        else -> Icons.Default.Error
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        scanRunning -> SoftBlueText
                                        scannedImei != null -> DarkGreenText
                                        else -> AlertDark
                                    },
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    when {
                                        scanRunning -> "Scanning"
                                        scannedImei != null -> "IMEI Found"
                                        boxPhoto == null -> "Awaiting Scan"
                                        else -> "Not Detected"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        scanRunning -> SoftBlueText
                                        scannedImei != null -> DarkGreenText
                                        else -> AlertDark
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Thumbnail of the actual captured box photo
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF1F5F9))
                                .border(1.dp, BorderLight, RoundedCornerShape(8.dp))
                        ) {
                            val photo = boxPhoto
                            if (photo != null) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = "Captured retail box photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = NavyDark.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                ) {
                                    Text(
                                        "SCANNED",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SurfaceWhite,
                                        modifier = Modifier
                                            .padding(vertical = 2.dp)
                                            .align(Alignment.Center)
                                    )
                                }
                            } else {
                                Icon(
                                    Icons.Outlined.DocumentScanner,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Extracted Identifiers
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EXTRACTED IDENTIFIERS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            val imei = scannedImei
                            Surface(shape = RoundedCornerShape(6.dp), color = SoftBluePill, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    if (imei != null) "IMEI:  $imei" else "IMEI:  Not detected yet",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (imei != null) SoftBlueText else TextMuted,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (boxPhoto != null) Icons.Default.CheckCircle else Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = if (boxPhoto != null) SuccessGreen else TextMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    scanNote ?: "Capture the box label to run OCR",
                                    fontSize = 10.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Audit Status banner
                    Surface(shape = RoundedCornerShape(10.dp), color = SoftBluePill, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = SoftBlueText, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pending Human & Optical Audit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SoftBlueText)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = SurfaceWhite) {
                                Text("Runs after submit", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Verification Standards (Strict Protocol)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verification Standards", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Text("Strict Protocol", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AlertDark)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    StandardItem(
                        title = "Original manufacturer packaging only",
                        desc = "Third-party replacement sleeves, generic boxes, or bulk wraps are automatically rejected by escrow."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StandardItem(
                        title = "IMEI 1, IMEI 2 & serial fully legible",
                        desc = "Numbers and primary barcodes must be completely visible without sticker tears or thumb obstruction."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StandardItem(
                        title = "Model, storage & color symmetry",
                        desc = "Packaging label must match the brand, model, storage and colour declared on your listing."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StandardItem(
                        title = "Zero optical glare or motion blur",
                        desc = "Automated computer vision confirms edge contrast > 94% on primary UPC/EAN code matrices."
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer security info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "256-bit Encrypted Identity Escrow • Verified Host Trust Tier",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            ErrorBanner(localError ?: state.error)
            InfoBanner(state.message)
            Spacer(modifier = Modifier.height(6.dp))

            PrimaryNavyButton(
                text = "Submit Box Verification & Publish Listing",
                leadingIcon = Icons.Outlined.Shield,
                onClick = {
                    val photo = boxPhoto
                    if (photo != null) {
                        localError = null
                        viewModel.uploadBoxPhoto(listingId, photo)
                    } else {
                        localError = "Please capture or choose a photo of your retail box first."
                    }
                },
                loading = state.loading
            )

            if (showGuide) {
                AlertDialog(
                    onDismissRequest = { showGuide = false },
                    title = {
                        Text(
                            "How to capture the box label",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    },
                    text = {
                        Text(
                            "Lay the box on a flat surface and fill the frame with the IMEI/serial sticker and barcode. Avoid glare, shadows and motion blur. Make sure both IMEI lines and the model/storage label are fully readable.",
                            fontSize = 13.sp,
                            color = TextMuted,
                            lineHeight = 18.sp
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showGuide = false }) {
                            Text("Got it", color = NavyBlue, fontWeight = FontWeight.Bold)
                        }
                    },
                    containerColor = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StandardItem(title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(SuccessBadgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(12.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(2.dp))
            Text(desc, fontSize = 11.sp, color = TextMuted, lineHeight = 15.sp)
        }
    }
}
