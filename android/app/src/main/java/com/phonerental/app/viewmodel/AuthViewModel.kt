package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.AuthResponse
import com.phonerental.app.data.remote.dto.KycStatusDto
import com.phonerental.app.data.remote.dto.RegisterRequest
import com.phonerental.app.data.remote.dto.UserDto
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.AuthRepository
import com.phonerental.app.data.repository.NotificationRepository
import com.phonerental.app.data.remote.dto.NotificationDto
import com.phonerental.app.data.session.Session
import com.phonerental.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val registered: Boolean = false,
    val justLoggedIn: Boolean = false
)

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
                    _state.value = AuthUiState(loading = false, justLoggedIn = true)
                    refreshProfile()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun register(fullName: String, email: String, phone: String, password: String, role: String) {
        if (fullName.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(error = "All fields are required")
            return
        }
        if (password.length < 6) {
            _state.value = _state.value.copy(error = "Password must be at least 6 characters")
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
                    _loading.value = false
                }
                is ApiResult.Error -> {
                    _error.value = r.message
                    _loading.value = false
                }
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
}
