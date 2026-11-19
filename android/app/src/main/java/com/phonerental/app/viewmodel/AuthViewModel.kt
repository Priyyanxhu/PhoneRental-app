package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.AuthResponse
import com.phonerental.app.data.remote.dto.KycStatusDto
import com.phonerental.app.data.remote.dto.MfaSetupDto
import com.phonerental.app.data.remote.dto.RegisterRequest
import com.phonerental.app.data.remote.dto.UserDto
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.AuthRepository
import com.phonerental.app.data.repository.NotificationRepository
import com.phonerental.app.data.remote.dto.NotificationDto
import com.phonerental.app.data.remote.dto.VerifyUpiResponse
import com.phonerental.app.data.session.Session
import com.phonerental.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import okhttp3.MultipartBody

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val registered: Boolean = false,
    val justLoggedIn: Boolean = false,
    val mfaToken: String? = null,
    val otpSent: Boolean = false,
    val otpPhone: String = "",
    val otpMessage: String? = null,
    val demoOtpCode: String? = null,
    val forgotPasswordLoading: Boolean = false,
    val forgotPasswordOtpSent: Boolean = false,
    val forgotPasswordMessage: String? = null,
    val forgotPasswordError: String? = null,
    val forgotPasswordDevOtp: String? = null,
    val passwordResetSuccess: Boolean = false
) {
    val mfaRequired: Boolean get() = !mfaToken.isNullOrBlank()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    val session: StateFlow<Session?> = MutableStateFlow<Session?>(null).also { flow ->
        viewModelScope.launch {
            repo.session.collect { flow.value = it }
        }
    }

    init {
        refreshProfile()
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(error = "Email and password are required")
            return
        }
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.login(email, password)) {
                is ApiResult.Success -> {
                    if (r.data.mfa_required && !r.data.mfa_token.isNullOrBlank()) {
                        _state.value = AuthUiState(loading = false, mfaToken = r.data.mfa_token)
                    } else {
                        _state.value = AuthUiState(loading = false, justLoggedIn = true)
                        refreshProfile()
                    }
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun verifyMfaLogin(code: String) {
        val mfaToken = _state.value.mfaToken
        if (mfaToken.isNullOrBlank()) {
            _state.value = _state.value.copy(error = "MFA session expired. Please sign in again.")
            return
        }
        val clean = code.trim()
        if (clean.length < 6) {
            _state.value = _state.value.copy(error = "Enter the 6-digit authenticator code")
            return
        }
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.verifyMfaLogin(mfaToken, clean)) {
                is ApiResult.Success -> {
                    _state.value = AuthUiState(loading = false, justLoggedIn = true)
                    refreshProfile()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun sendOtp(phone: String, mode: String? = null) {
        val clean = phone.trim().replace(Regex("[^0-9]"), "")
        if (clean.length < 10) {
            _state.value = _state.value.copy(error = "Enter a valid 10-digit mobile number")
            return
        }
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.sendOtp(clean, mode = mode)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        otpSent = true,
                        otpPhone = clean,
                        otpMessage = r.data.message ?: "OTP sent to +91 $clean",
                        demoOtpCode = r.data.otp ?: "123456"
                    )
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun verifyOtp(phone: String, otp: String, mode: String? = null) {
        val cleanPhone = phone.trim().replace(Regex("[^0-9]"), "")
        val cleanOtp = otp.trim()
        if (cleanPhone.length < 10) {
            _state.value = _state.value.copy(error = "Enter a valid 10-digit mobile number")
            return
        }
        if (cleanOtp.length != 6) {
            _state.value = _state.value.copy(error = "Enter the 6-digit OTP code")
            return
        }
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.verifyOtp(cleanPhone, cleanOtp, mode = mode)) {
                is ApiResult.Success -> {
                    _state.value = AuthUiState(loading = false, justLoggedIn = true)
                    refreshProfile()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun resetOtp() {
        _state.value = _state.value.copy(otpSent = false, otpMessage = null, demoOtpCode = null, error = null)
    }

    fun requestPasswordReset(email: String) {
        val clean = email.trim().lowercase()
        if (clean.isBlank() || !clean.contains("@")) {
            _state.value = _state.value.copy(forgotPasswordError = "Enter a valid registered email address")
            return
        }
        _state.value = _state.value.copy(
            forgotPasswordLoading = true,
            forgotPasswordError = null,
            forgotPasswordMessage = null,
            passwordResetSuccess = false
        )
        viewModelScope.launch {
            when (val r = repo.forgotPassword(clean)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        forgotPasswordLoading = false,
                        forgotPasswordOtpSent = true,
                        forgotPasswordMessage = r.data.message ?: "6-digit reset code sent to $clean",
                        forgotPasswordDevOtp = r.data.devOtp
                    )
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        forgotPasswordLoading = false,
                        forgotPasswordError = r.message
                    )
                }
            }
        }
    }

    fun confirmPasswordReset(email: String, otp: String, newPassword: String, confirmPassword: String) {
        val cleanEmail = email.trim().lowercase()
        val cleanOtp = otp.trim()
        if (cleanOtp.length != 6) {
            _state.value = _state.value.copy(forgotPasswordError = "Enter the 6-digit code sent to your email")
            return
        }
        if (newPassword.length < 6) {
            _state.value = _state.value.copy(forgotPasswordError = "New password must be at least 6 characters")
            return
        }
        if (newPassword != confirmPassword) {
            _state.value = _state.value.copy(forgotPasswordError = "Passwords do not match")
            return
        }
        _state.value = _state.value.copy(forgotPasswordLoading = true, forgotPasswordError = null)
        viewModelScope.launch {
            when (val r = repo.resetPassword(cleanEmail, cleanOtp, newPassword)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        forgotPasswordLoading = false,
                        passwordResetSuccess = true,
                        forgotPasswordMessage = r.data.message ?: "Password updated! Please sign in.",
                        forgotPasswordError = null
                    )
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        forgotPasswordLoading = false,
                        forgotPasswordError = r.message
                    )
                }
            }
        }
    }

    fun clearForgotPasswordState() {
        _state.value = _state.value.copy(
            forgotPasswordLoading = false,
            forgotPasswordOtpSent = false,
            forgotPasswordMessage = null,
            forgotPasswordError = null,
            forgotPasswordDevOtp = null,
            passwordResetSuccess = false
        )
    }

    fun cancelMfa() {
        _state.value = AuthUiState()
    }

    fun register(fullName: String, email: String, phone: String, password: String, role: String) {
        if (fullName.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(error = "All fields are required")
            return
        }
        if (password.length < 8) {
            _state.value = _state.value.copy(error = "Password must be at least 8 characters")
            return
        }
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.register(RegisterRequest(email, phone, password, role, fullName))) {
                is ApiResult.Success -> {
                    _state.value = AuthUiState(loading = false, registered = true, justLoggedIn = true)
                    refreshProfile()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun registerWithPhoto(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        profilePhoto: MultipartBody.Part?
    ) {
        if (fullName.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(error = "All fields are required")
            return
        }
        if (password.length < 8) {
            _state.value = _state.value.copy(error = "Password must be at least 8 characters")
            return
        }
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.registerWithPhoto(email, phone, password, role, fullName, profilePhoto)) {
                is ApiResult.Success -> {
                    _state.value = AuthUiState(loading = false, registered = true, justLoggedIn = true)
                    refreshProfile()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun refreshProfile() {
        viewModelScope.launch {
            val s = repo.currentSession()
            if (s.isLoggedIn) {
                when (val r = repo.me()) {
                    is ApiResult.Success -> { /* session updated inside repo */ }
                    is ApiResult.Error -> {
                        if (r.code == 401) {
                            repo.logout()
                        }
                    }
                }
            }
        }
    }

    fun uploadKyc(document: File, selfie: File?, documentNo: String?) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.uploadKyc(document, selfie, documentNo)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false)
                    refreshProfile()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun kycStatus(onResult: (KycStatusDto?) -> Unit) {
        viewModelScope.launch {
            when (val r = repo.kycStatus()) {
                is ApiResult.Success -> onResult(r.data)
                is ApiResult.Error -> onResult(null)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _state.value = AuthUiState()
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null, registered = false, justLoggedIn = false)
    }

    fun clearFlags() {
        _state.value = _state.value.copy(registered = false, justLoggedIn = false)
    }
}

data class NotificationUiState(
    val items: List<NotificationDto> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val repo: NotificationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationUiState())
    val state: StateFlow<NotificationUiState> = _state.asStateFlow()

    fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.list()) {
                is ApiResult.Success -> _state.value = NotificationUiState(items = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            when (repo.markRead(id)) {
                is ApiResult.Success -> {
                    val now = DateUtils.nowIso()
                    _state.value = _state.value.copy(
                        items = _state.value.items.map {
                            if (it.id == id) it.copy(read_at = it.read_at ?: now) else it
                        }
                    )
                }
                is ApiResult.Error -> { /* keep list as-is */ }
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            when (repo.markAllRead()) {
                is ApiResult.Success -> {
                    val now = DateUtils.nowIso()
                    _state.value = _state.value.copy(
                        items = _state.value.items.map { it.copy(read_at = it.read_at ?: now) }
                    )
                }
                is ApiResult.Error -> { /* no-op */ }
            }
        }
    }
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repo: AuthRepository
) : ViewModel() {

    private val _user = MutableStateFlow<UserDto?>(null)
    val user: StateFlow<UserDto?> = _user.asStateFlow()

    val biometricLockEnabled: StateFlow<Boolean> = repo.session
        .map { it.biometricLockEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _mfaEnabled = MutableStateFlow(false)
    val mfaEnabled: StateFlow<Boolean> = _mfaEnabled.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun load() {
        _loading.value = true
        _error.value = null
        viewModelScope.launch {
            when (val r = repo.me()) {
                is ApiResult.Success -> {
                    _user.value = r.data
                    _mfaEnabled.value = r.data.mfa_enabled
                    _loading.value = false
                }
                is ApiResult.Error -> {
                    _error.value = r.message
                    _loading.value = false
                }
            }
        }
        loadMfaStatus()
    }

    fun loadMfaStatus() {
        viewModelScope.launch {
            when (val r = repo.mfaStatus()) {
                is ApiResult.Success -> _mfaEnabled.value = r.data.mfa_enabled
                is ApiResult.Error -> { /* keep current state */ }
            }
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            repo.setBiometricLock(enabled)
        }
    }

    fun setupMfa(onResult: (MfaSetupDto?) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            when (val r = repo.mfaSetup()) {
                is ApiResult.Success -> onResult(r.data)
                is ApiResult.Error -> onError(r.message)
            }
        }
    }

    fun enableMfa(code: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            when (val r = repo.mfaEnable(code)) {
                is ApiResult.Success -> {
                    _mfaEnabled.value = true
                    onSuccess(r.data)
                }
                is ApiResult.Error -> onError(r.message)
            }
        }
    }

    fun disableMfa(password: String, code: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            when (val r = repo.mfaDisable(password, code)) {
                is ApiResult.Success -> {
                    _mfaEnabled.value = false
                    onSuccess(r.data)
                }
                is ApiResult.Error -> onError(r.message)
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.logout()
            onDone()
        }
    }

    fun deleteAccount(
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        _loading.value = true
        _error.value = null
        viewModelScope.launch {
            when (val r = repo.deleteAccount()) {
                is ApiResult.Success -> {
                    _user.value = null
                    _loading.value = false
                    onSuccess(r.data)
                }
                is ApiResult.Error -> {
                    _error.value = r.message
                    _loading.value = false
                    onError(r.message)
                }
            }
        }
    }

    fun updatePayoutAccount(
        upiId: String?,
        bankName: String? = null,
        bankNo: String? = null,
        ifsc: String? = null,
        holderName: String? = null,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        _loading.value = true
        viewModelScope.launch {
            when (val r = repo.updatePayoutAccount(upiId, bankName, bankNo, ifsc, holderName)) {
                is ApiResult.Success -> {
                    _loading.value = false
                    load() // Reload user profile to refresh updated payout details
                    onSuccess(r.data.message ?: "Payout account linked successfully")
                }
                is ApiResult.Error -> {
                    _loading.value = false
                    onError(r.message)
                }
            }
        }
    }

    fun verifyUpi(upiId: String, onResult: (VerifyUpiResponse) -> Unit) {
        viewModelScope.launch {
            when (val r = repo.verifyUpi(upiId)) {
                is ApiResult.Success -> onResult(r.data)
                is ApiResult.Error -> onResult(VerifyUpiResponse(valid = false, error = r.message))
            }
        }
    }
}
