package com.phonerental.app.ui.screens.auth

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.LegalDocument
import com.phonerental.app.viewmodel.AuthViewModel
import coil.compose.rememberAsyncImagePainter
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onGoRegister: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var isPhoneOtpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var totpCode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }
    var resetOtpInput by remember { mutableStateOf("") }
    var resetNewPassword by remember { mutableStateOf("") }
    var resetConfirmPassword by remember { mutableStateOf("") }
    var showResetPassword by remember { mutableStateOf(false) }

    LaunchedEffect(state.justLoggedIn) {
        if (state.justLoggedIn) {
            viewModel.clearFlags()
            onLoggedIn()
        }
    }

    Scaffold(containerColor = LightBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(NavyBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.PhoneAndroid,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Welcome back",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = TextDark
            )
            Text(
                "Sign in to rent, list, and manage your phones",
                fontSize = 13.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            if (!state.mfaRequired) {
                // Sign In Mode Tabs: Email & Password vs Mobile OTP
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BorderLight.copy(alpha = 0.6f))
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (!isPhoneOtpMode) SurfaceWhite else Color.Transparent)
                            .clickable {
                                isPhoneOtpMode = false
                                viewModel.clearError()
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Email & Password",
                            fontSize = 12.sp,
                            fontWeight = if (!isPhoneOtpMode) FontWeight.Bold else FontWeight.Medium,
                            color = if (!isPhoneOtpMode) NavyBlue else TextMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isPhoneOtpMode) SurfaceWhite else Color.Transparent)
                            .clickable {
                                isPhoneOtpMode = true
                                viewModel.clearError()
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Mobile OTP",
                            fontSize = 12.sp,
                            fontWeight = if (isPhoneOtpMode) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPhoneOtpMode) NavyBlue else TextMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (state.mfaRequired) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Two-Factor Verification",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Enter the 6-digit code from your authenticator app to complete sign in.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        AuthTextField(
                            value = totpCode,
                            onValueChange = { input ->
                                totpCode = input.filter { it.isDigit() }.take(6)
                            },
                            label = "6-digit Authenticator Code",
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            keyboardType = KeyboardType.Number
                        )

                        state.error?.let { err ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Danger.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    err,
                                    fontSize = 12.sp,
                                    color = Danger,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        PrimaryNavyButton(
                            text = "Verify & Sign In",
                            onClick = { viewModel.verifyMfaLogin(totpCode) },
                            loading = state.loading,
                            enabled = totpCode.trim().length == 6
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                totpCode = ""
                                viewModel.cancelMfa()
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Use a different account", fontSize = 12.sp, color = BrandBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else if (!isPhoneOtpMode) {
                AuthTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email",
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                    keyboardType = KeyboardType.Email
                )
                Spacer(modifier = Modifier.height(14.dp))
                AuthTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Forgot Password?",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlue,
                        modifier = Modifier
                            .clickable {
                                resetEmailInput = email.trim()
                                resetOtpInput = ""
                                resetNewPassword = ""
                                resetConfirmPassword = ""
                                viewModel.clearForgotPasswordState()
                                showForgotPasswordDialog = true
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }

                state.error?.let { err ->
                    Spacer(modifier = Modifier.height(12.dp))
                    if (err.contains("blocked", ignoreCase = true) || err.contains("suspended", ignoreCase = true)) {
                        AccountBlockedCard(
                            reason = err,
                            onContactSupport = { /* contact support */ }
                        )
                    } else if (err.contains("not found", ignoreCase = true) || err.contains("register", ignoreCase = true) || err.contains("deleted", ignoreCase = true)) {
                        AccountNotFoundRegisterCard(
                            emailOrPhone = email.ifBlank { "your email" },
                            onRegisterClick = { onGoRegister() }
                        )
                    } else if (err.contains("verification", ignoreCase = true) || err.contains("verify", ignoreCase = true)) {
                        AccountVerificationPendingCard(
                            emailOrPhone = email.ifBlank { "your email" },
                            onResendVerification = { viewModel.login(email, password) }
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Danger.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                err,
                                fontSize = 12.sp,
                                color = Danger,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                PrimaryNavyButton(
                    text = "Sign In",
                    onClick = { viewModel.login(email, password) },
                    loading = state.loading,
                    enabled = email.isNotBlank() && password.isNotBlank()
                )
            } else {
                // Phone & OTP Flow
                if (!state.otpSent) {
                    AuthTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.filter { c -> c.isDigit() }.take(10) },
                        label = "Mobile Number (10 digits)",
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                        keyboardType = KeyboardType.Phone
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "We will send a 6-digit verification code to this mobile number.",
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )

                    state.error?.let { err ->
                        Spacer(modifier = Modifier.height(12.dp))
                        if (err.contains("not found", ignoreCase = true) || err.contains("register", ignoreCase = true) || err.contains("deleted", ignoreCase = true)) {
                            AccountNotFoundRegisterCard(
                                emailOrPhone = phoneInput.ifBlank { "your mobile number" },
                                onRegisterClick = { onGoRegister() }
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Danger.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(err, fontSize = 12.sp, color = Danger, fontWeight = FontWeight.Medium, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    PrimaryNavyButton(
                        text = "Send OTP Code",
                        onClick = { viewModel.sendOtp(phoneInput, mode = "login") },
                        loading = state.loading,
                        enabled = phoneInput.length == 10
                    )
                } else {
                    OtpStateBanner(
                        state = if (state.error != null) AppAuthState.OTP_VERIFICATION_FAILED else AppAuthState.OTP_SENT,
                        phone = state.otpPhone.ifBlank { phoneInput },
                        remainingSeconds = 0,
                        errorMessage = state.error,
                        onResendOtp = { viewModel.sendOtp(phoneInput, mode = "login") }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Enter Verification Code",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                state.otpMessage ?: "OTP sent to +91 ${state.otpPhone}",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                            state.demoOtpCode?.let { code ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BrandBlue.copy(alpha = 0.08f),
                                    modifier = Modifier.clickable { otpInput = code }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Test Code: ", fontSize = 11.sp, color = TextMuted)
                                        Text(code, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("(Tap to fill)", fontSize = 11.sp, color = BrandBlue)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            AuthTextField(
                                value = otpInput,
                                onValueChange = { otpInput = it.filter { c -> c.isDigit() }.take(6) },
                                label = "6-Digit OTP",
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                                keyboardType = KeyboardType.Number
                            )

                            state.error?.let { err ->
                                Spacer(modifier = Modifier.height(12.dp))
                                if (err.contains("not found", ignoreCase = true) || err.contains("register", ignoreCase = true) || err.contains("deleted", ignoreCase = true)) {
                                    AccountNotFoundRegisterCard(
                                        emailOrPhone = state.otpPhone.ifBlank { phoneInput },
                                        onRegisterClick = { onGoRegister() }
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Danger.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(err, fontSize = 12.sp, color = Danger, fontWeight = FontWeight.Medium, modifier = Modifier.padding(12.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            PrimaryNavyButton(
                                text = "Verify & Sign In",
                                onClick = { viewModel.verifyOtp(state.otpPhone, otpInput, mode = "login") },
                                loading = state.loading,
                                enabled = otpInput.length == 6
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = {
                                    otpInput = ""
                                    viewModel.resetOtp()
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Change mobile number", fontSize = 12.sp, color = BrandBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("New to PhoneRent?", fontSize = 13.sp, color = TextMuted)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Create account",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue,
                    modifier = Modifier.clickable { onGoRegister() }
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                "By continuing you agree to our Terms and Privacy Policy.",
                fontSize = 11.sp,
                color = TextSubtle,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
            LegalLinksRow(onSelect = { activeLegalDoc = it })
        }
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(document = doc, onDismiss = { activeLegalDoc = null })
    }

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!state.forgotPasswordLoading) {
                    showForgotPasswordDialog = false
                    viewModel.clearForgotPasswordState()
                }
            },
            title = {
                Text(
                    text = if (state.passwordResetSuccess) "Password Updated" else "Reset Password",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.passwordResetSuccess) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SuccessGreen.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.forgotPasswordMessage ?: "Password reset successful! You can now sign in with your new password.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (!state.forgotPasswordOtpSent) {
                        Text(
                            text = "Enter your registered email address. We'll send you a 6-digit verification code via email.",
                            fontSize = 12.5.sp,
                            color = TextMuted,
                            lineHeight = 17.sp
                        )
                        AuthTextField(
                            value = resetEmailInput,
                            onValueChange = { resetEmailInput = it },
                            label = "Registered Email",
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                            keyboardType = KeyboardType.Email
                        )
                    } else {
                        Text(
                            text = state.forgotPasswordMessage ?: "Enter the 6-digit code sent to $resetEmailInput and choose a new password.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                        state.forgotPasswordDevOtp?.let { devCode ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SoftBluePill,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Dev Test Code: $devCode",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlue,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        AuthTextField(
                            value = resetOtpInput,
                            onValueChange = { resetOtpInput = it.filter { c -> c.isDigit() }.take(6) },
                            label = "6-Digit Email Code",
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                            keyboardType = KeyboardType.Number
                        )
                        AuthTextField(
                            value = resetNewPassword,
                            onValueChange = { resetNewPassword = it },
                            label = "New Password (min 6 chars)",
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                            keyboardType = KeyboardType.Password,
                            visualTransformation = if (showResetPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showResetPassword = !showResetPassword }) {
                                    Icon(
                                        if (showResetPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )
                        AuthTextField(
                            value = resetConfirmPassword,
                            onValueChange = { resetConfirmPassword = it },
                            label = "Confirm New Password",
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                            keyboardType = KeyboardType.Password,
                            visualTransformation = if (showResetPassword) VisualTransformation.None else PasswordVisualTransformation()
                        )
                        TextButton(
                            onClick = { viewModel.requestPasswordReset(resetEmailInput) },
                            enabled = !state.forgotPasswordLoading
                        ) {
                            Text("Resend code", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                        }
                    }

                    state.forgotPasswordError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Danger.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                fontSize = 12.sp,
                                color = Danger,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (state.passwordResetSuccess) {
                    Button(
                        onClick = {
                            email = resetEmailInput.trim()
                            password = ""
                            showForgotPasswordDialog = false
                            viewModel.clearForgotPasswordState()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
                    ) {
                        Text("Back to Sign In", fontWeight = FontWeight.Bold)
                    }
                } else if (!state.forgotPasswordOtpSent) {
                    Button(
                        onClick = { viewModel.requestPasswordReset(resetEmailInput) },
                        enabled = !state.forgotPasswordLoading && resetEmailInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
                    ) {
                        Text(if (state.forgotPasswordLoading) "Sending..." else "Send Reset Code", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            viewModel.confirmPasswordReset(
                                email = resetEmailInput,
                                otp = resetOtpInput,
                                newPassword = resetNewPassword,
                                confirmPassword = resetConfirmPassword
                            )
                        },
                        enabled = !state.forgotPasswordLoading && resetOtpInput.length == 6 && resetNewPassword.length >= 6,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
                    ) {
                        Text(if (state.forgotPasswordLoading) "Updating..." else "Reset Password", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (!state.passwordResetSuccess) {
                    TextButton(
                        onClick = {
                            showForgotPasswordDialog = false
                            viewModel.clearForgotPasswordState()
                        },
                        enabled = !state.forgotPasswordLoading
                    ) {
                        Text("Cancel", color = TextMuted)
                    }
                }
            }
        )
    }
}

@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onGoLogin: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val role = "both"
    var showPassword by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }
    var profilePhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showImagePicker by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && profilePhotoUri != null) {
            val file = File(context.cacheDir, "profile_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(profilePhotoUri!!)!!.use { stream ->
                file.outputStream().use { out -> stream.copyTo(out) }
            }
            val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
            val photoPart = MultipartBody.Part.createFormData("profile_photo", file.name, requestFile)
            viewModel.registerWithPhoto(fullName, email, phone, password, role, photoPart)
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            profilePhotoUri = it
            val file = File(context.cacheDir, "profile_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(it)?.use { stream ->
                file.outputStream().use { out -> stream.copyTo(out) }
            }
        }
    }

    LaunchedEffect(state.justLoggedIn) {
        if (state.justLoggedIn) {
            viewModel.clearFlags()
            onRegistered()
        }
    }

    Scaffold(containerColor = LightBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Create your account",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Sign up to rent or lend smartphones securely",
                fontSize = 13.sp,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(
                        if (profilePhotoUri != null) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = 0.1f),
                        RoundedCornerShape(50.dp)
                    )
                    .clickable { showImagePicker = true },
                contentAlignment = Alignment.Center
            ) {
                if (profilePhotoUri != null) {
                    Image(
                        painter = rememberAsyncImagePainter(profilePhotoUri),
                        contentDescription = "Profile photo",
                        modifier = Modifier.size(100.dp).clip(RoundedCornerShape(50.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Add photo",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Text(
                "Add profile photo (optional)",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            AuthTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = "Full name",
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) }
            )
            Spacer(modifier = Modifier.height(14.dp))
            AuthTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                keyboardType = KeyboardType.Email
            )
            Spacer(modifier = Modifier.height(14.dp))
            AuthTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone (e.g. 9876543210)",
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                keyboardType = KeyboardType.Phone
            )
            Spacer(modifier = Modifier.height(14.dp))
            AuthTextField(
                value = password,
                onValueChange = { password = it },
                label = "Password (min 8 chars)",
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                keyboardType = KeyboardType.Password,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )

            state.error?.let { err ->
                Spacer(modifier = Modifier.height(12.dp))
                if (err.contains("already exists", ignoreCase = true) || err.contains("already registered", ignoreCase = true) || err.contains("log in instead", ignoreCase = true) || err.contains("sign in instead", ignoreCase = true)) {
                    AccountAlreadyExistsLoginCard(
                        emailOrPhone = email.ifBlank { phone.ifBlank { "your email/mobile" } },
                        onLoginClick = { onGoLogin() }
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Danger.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(err, fontSize = 12.sp, color = Danger, fontWeight = FontWeight.Medium, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            PrimaryNavyButton(
                text = "Create Account",
                onClick = {
                    if (profilePhotoUri != null) {
                        val file = File(context.cacheDir, "profile_${System.currentTimeMillis()}.jpg")
                        context.contentResolver.openInputStream(profilePhotoUri!!)!!.use { stream ->
                            file.outputStream().use { out -> stream.copyTo(out) }
                        }
                        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                        val photoPart = MultipartBody.Part.createFormData("profile_photo", file.name, requestFile)
                        viewModel.registerWithPhoto(fullName, email, phone, password, role, photoPart)
                    } else {
                        viewModel.register(fullName, email, phone, password, role)
                    }
                },
                loading = state.loading,
                enabled = fullName.isNotBlank() && email.isNotBlank() && phone.isNotBlank() && password.isNotBlank()
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Already have an account?", fontSize = 13.sp, color = TextMuted)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Sign in",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue,
                    modifier = Modifier.clickable { onGoLogin() }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            LegalLinksRow(onSelect = { activeLegalDoc = it })
        }
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(document = doc, onDismiss = { activeLegalDoc = null })
    }

    if (showImagePicker) {
        AlertDialog(
            onDismissRequest = { showImagePicker = false },
            title = {
                Text("Add Profile Photo", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    TextButton(onClick = {
                        showImagePicker = false
                        pickImageLauncher.launch("image/*")
                    }) {
                        Text("Choose from gallery")
                    }
                    TextButton(onClick = {
                        showImagePicker = false
                        val uri = File.createTempFile("profile", ".jpg", context.cacheDir)
                        profilePhotoUri = Uri.fromFile(uri)
                        takePictureLauncher.launch(profilePhotoUri!!)
                    }) {
                        Text("Take a photo")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImagePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LegalLinksRow(onSelect: (LegalDocument) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = { onSelect(LegalDocument.TERMS) }) {
            Text("Terms of Service", fontSize = 12.sp, color = BrandBlue, fontWeight = FontWeight.SemiBold)
        }
        Text("•", fontSize = 12.sp, color = TextSubtle)
        TextButton(onClick = { onSelect(LegalDocument.PRIVACY) }) {
            Text("Privacy Policy", fontSize = 12.sp, color = BrandBlue, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BrandBlue,
            unfocusedBorderColor = BorderLight,
            focusedLabelColor = BrandBlue,
            unfocusedLabelColor = TextMuted,
            focusedTextColor = TextDark,
            unfocusedTextColor = TextDark,
            cursorColor = BrandBlue
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
