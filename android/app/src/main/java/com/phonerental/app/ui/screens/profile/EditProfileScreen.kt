package com.phonerental.app.ui.screens.profile

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.ui.components.DetailTopBar
import com.phonerental.app.ui.components.ErrorBanner
import com.phonerental.app.ui.components.InfoBanner
import com.phonerental.app.ui.components.PrimaryNavyButton
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.ImageUrlResolver
import com.phonerental.app.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    navController: NavHostController,
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val user by viewModel.user.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var fullNameInput by remember(user) { mutableStateOf(user?.full_name.orEmpty()) }
    var phoneInput by remember(user) { mutableStateOf(user?.phone.orEmpty()) }
    var emailInput by remember(user) { mutableStateOf(user?.email.orEmpty()) }
    var profileImageUri by remember { mutableStateOf<Uri?>(null) }
    var profileImageBase64 by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var profilePhotoError by remember { mutableStateOf<String?>(null) }

    // Validation constants
    LaunchedEffect(Unit) {
        viewModel.load()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            // Validate file before processing
            val validationError = validateProfilePhoto(uri, context.contentResolver)
            if (validationError != null) {
                profilePhotoError = validationError
                profileImageUri = null
                profileImageBase64 = null
                return@rememberLauncherForActivityResult
            }

            profilePhotoError = null
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null || bytes.isEmpty()) {
                    profilePhotoError = "Unable to read the selected image."
                    return@rememberLauncherForActivityResult
                }
                if (bytes.size > MAX_FILE_SIZE) {
                    profilePhotoError = "Image size must be less than 5MB"
                    return@rememberLauncherForActivityResult
                }
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                profileImageUri = uri
                profileImageBase64 = "data:$mimeType;base64,$base64"
            } catch (_: Exception) {
                profilePhotoError = "Failed to process image. Please try again."
            }
        }
    }

    val initials = fullNameInput
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifBlank { "U" }

    val isVerified = user?.kyc_status.equals("verified", ignoreCase = true) ||
            user?.kyc_status.equals("approved", ignoreCase = true)

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            DetailTopBar(
                title = "Edit Profile",
                onBack = onBack
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Photo Circle with Camera Upload Badge
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clickable { photoPickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                val photoUrlToDisplay: Any? = profileImageUri
                    ?: user?.profile_photo_url?.takeIf { it.isNotBlank() }?.let { ImageUrlResolver.resolve(it) }
                if (photoUrlToDisplay != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(photoUrlToDisplay)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Profile Photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(3.dp, BrandBlue, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFFDBEAFE), Color(0xFFE0F2FE))
                                )
                            )
                            .border(3.dp, SurfaceWhite, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyBlue
                        )
                    }
                }

                // Camera Upload Badge
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF0F172A))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.AddAPhoto,
                        contentDescription = "Upload Profile Photo",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = "Tap to upload new profile picture",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            profilePhotoError?.let { error ->
                Text(
                    text = error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Red,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Profile Form Card
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Account Information",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Full Name", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = fullNameInput,
                        onValueChange = { fullNameInput = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Outlined.Person, contentDescription = null, tint = TextMuted)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Mobile Number", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        leadingIcon = {
                            Icon(Icons.Outlined.Phone, contentDescription = null, tint = TextMuted)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Email Address", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        leadingIcon = {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = TextMuted)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            ErrorBanner(errorMessage)
            InfoBanner(successMessage)

            Spacer(modifier = Modifier.height(8.dp))

            PrimaryNavyButton(
                text = "Save Profile Changes",
                loading = isSaving,
                enabled = profilePhotoError == null,
                onClick = {
                    if (profilePhotoError != null) return@PrimaryNavyButton
                    errorMessage = null
                    successMessage = null
                    if (fullNameInput.trim().length < 2) {
                        errorMessage = "Please enter your full name (at least 2 characters)."
                        return@PrimaryNavyButton
                    }
                    val phoneDigits = phoneInput.trim().replace(Regex("\\D"), "")
                    if (phoneDigits.length !in 10..15) {
                        errorMessage = "Please enter a valid 10-digit mobile number."
                        return@PrimaryNavyButton
                    }
                    if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(emailInput.trim())) {
                        errorMessage = "Please enter a valid email address."
                        return@PrimaryNavyButton
                    }
                    isSaving = true
                    viewModel.updateProfile(
                        fullName = fullNameInput.trim(),
                        phone = phoneInput.trim(),
                        email = emailInput.trim(),
                        profilePhotoUrl = profileImageBase64,
                        onSuccess = { _ ->
                            isSaving = false
                            successMessage = "Profile updated successfully!"
                            onBack()
                        },
                        onError = { err ->
                            isSaving = false
                            errorMessage = err
                        }
                    )
                }
            )
        }
    }
}

private const val MAX_FILE_SIZE = 5 * 1024 * 1024 // 5MB
private val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/png", "image/jpg", "image/webp")

private fun validateProfilePhoto(uri: Uri, contentResolver: ContentResolver): String? {
    // Check file size
    val cursor = contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
    val size = cursor?.use {
        if (it.moveToFirst()) it.getLong(0) else -1L
    } ?: -1L

    if (size > MAX_FILE_SIZE) {
        return "Image size must be less than 5MB"
    }

    // Check MIME type when reported by provider
    val mimeType = contentResolver.getType(uri)
    if (mimeType != null && mimeType.lowercase() !in ALLOWED_MIME_TYPES) {
        return "Only JPEG, PNG, and WebP images are allowed"
    }

    return null
}
