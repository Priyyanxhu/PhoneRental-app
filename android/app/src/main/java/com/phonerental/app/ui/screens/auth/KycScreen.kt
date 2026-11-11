package com.phonerental.app.ui.screens.auth

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.AuthViewModel
import java.io.File

@Composable
fun KycScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var kycStatus by remember { mutableStateOf<String?>(null) }
    var rejectionReason by remember { mutableStateOf<String?>(null) }
    var documentNo by remember { mutableStateOf("") }
    var documentFile by remember { mutableStateOf<File?>(null) }
    var selfieFile by remember { mutableStateOf<File?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.kycStatus {
            kycStatus = it?.kyc_status
            rejectionReason = it?.kyc_rejection_reason
        }
    }

    val docCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let { saveBitmap(context, it, "kyc_doc")?.let { f -> documentFile = f; localError = null } }
            ?: run { localError = "Could not capture document photo" }
    }
    val selfieCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let { saveBitmap(context, it, "kyc_selfie")?.let { f -> selfieFile = f; localError = null } }
            ?: run { localError = "Could not capture selfie" }
    }
    val docGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { copyUri(context, it, "kyc_doc_g")?.let { f -> documentFile = f; localError = null } }
    }
    val selfieGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { copyUri(context, it, "kyc_selfie_g")?.let { f -> selfieFile = f; localError = null } }
    }

    var pendingCameraAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingCameraAction
        pendingCameraAction = null
        if (granted) {
            try {
                action?.invoke()
            } catch (_: Exception) {
                localError = "No camera app available. Please use Gallery instead."
            }
        } else {
            localError = "Camera permission denied. Use gallery instead."
        }
    }

    fun ensureCamera(block: () -> Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            try {
                block()
            } catch (_: Exception) {
                localError = "No camera app available. Please use Gallery instead."
            }
        } else {
            pendingCameraAction = block
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        containerColor = LightBg,
        topBar = {
            Surface(color = SurfaceWhite, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("KYC Verification", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status banner
            when (kycStatus) {
                "verified" -> StatusBanner(
                    color = SuccessBadgeBg,
                    textColor = DarkGreenText,
                    title = "KYC Verified",
                    subtitle = "Your identity has been approved. You can list and rent phones."
                )
                "pending" -> StatusBanner(
                    color = AlertLight,
                    textColor = AlertDark,
                    title = "Verification in progress",
                    subtitle = "Our team is reviewing your documents. You'll be notified once approved."
                )
                "rejected" -> StatusBanner(
                    color = Danger.copy(alpha = 0.1f),
                    textColor = Danger,
                    title = "Verification rejected",
                    subtitle = rejectionReason ?: "Please re-upload a clearer document and selfie."
                )
                else -> StatusBanner(
                    color = SoftBluePill,
                    textColor = SoftBlueText,
                    title = "KYC required",
                    subtitle = "Upload your government ID and a selfie to list or rent phones (PRD AUTH-03)."
                )
            }

            // Document number
            AuthTextField(
                value = documentNo,
                onValueChange = { documentNo = it },
                label = "Aadhaar / Government ID number",
                leadingIcon = {
                    Icon(Icons.Outlined.Badge, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                },
                keyboardType = KeyboardType.Number
            )

            // Document photo
            ImagePickerCard(
                title = "Government ID photo",
                subtitle = "Clear photo of Aadhaar / passport / driver's license",
                file = documentFile,
                onCamera = { ensureCamera { docCameraLauncher.launch(null) } },
                onGallery = { docGalleryLauncher.launch("image/*") }
            )

            // Selfie
            ImagePickerCard(
                title = "Selfie",
                subtitle = "Front-facing photo of you holding the ID (optional but recommended)",
                file = selfieFile,
                onCamera = { ensureCamera { selfieCameraLauncher.launch(null) } },
                onGallery = { selfieGalleryLauncher.launch("image/*") }
            )

            localError?.let {
                Text(it, fontSize = 12.sp, color = Danger, fontWeight = FontWeight.Medium)
            }
            state.error?.let {
                Text(it, fontSize = 12.sp, color = Danger, fontWeight = FontWeight.Medium)
            }

            PrimaryNavyButton(
                text = when (kycStatus) {
                    "rejected" -> "Re-submit KYC"
                    "pending" -> "Update documents"
                    "verified" -> "Documents on file"
                    else -> "Submit for verification"
                },
                onClick = {
                    val doc = documentFile
                    if (doc == null) {
                        localError = "Please capture or select your ID document photo"
                    } else {
                        localError = null
                        viewModel.uploadKyc(doc, selfieFile, documentNo.ifBlank { null })
                    }
                },
                loading = state.loading,
                enabled = documentFile != null && kycStatus != "verified"
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Documents are encrypted at rest and only accessible to verification staff. Aadhaar numbers are masked per UIDAI guidelines.",
                fontSize = 11.sp,
                color = TextSubtle,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )

            if (kycStatus == "verified") {
                PrimaryNavyButton(text = "Continue", onClick = onDone, trailingArrow = true)
            }
        }
    }
}

@Composable
private fun StatusBanner(color: Color, textColor: Color, title: String, subtitle: String) {
    Surface(shape = RoundedCornerShape(14.dp), color = color, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textColor)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, fontSize = 12.sp, color = textColor.copy(alpha = 0.85f), lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun ImagePickerCard(
    title: String,
    subtitle: String,
    file: File?,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, if (file != null) SuccessGreen.copy(alpha = 0.5f) else BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (file != null) SuccessBadgeBg else SoftBluePill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (file != null) Icons.Outlined.Fingerprint else Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        tint = if (file != null) SuccessGreen else NavyBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(
                        if (file != null) "Photo selected (${file.name})" else subtitle,
                        fontSize = 11.sp,
                        color = if (file != null) SuccessGreen else TextMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onCamera,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyBlue)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Camera", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NavyBlue)
                }
                OutlinedButton(
                    onClick = onGallery,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyBlue)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NavyBlue)
                }
            }
        }
    }
}

private fun saveBitmap(context: android.content.Context, bitmap: Bitmap, prefix: String): File? = try {
    val file = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
    file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
    file
} catch (_: Exception) {
    null
}

private fun copyUri(context: android.content.Context, uri: Uri, prefix: String): File? = try {
    val file = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    file
} catch (_: Exception) {
    null
}
