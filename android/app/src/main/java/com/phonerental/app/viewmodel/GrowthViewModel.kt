package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.PayoutDto
import com.phonerental.app.data.remote.dto.ReferralDto
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.GrowthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GrowthUiState(
    val loading: Boolean = false,
    val referrals: List<ReferralDto> = emptyList(),
    val payouts: List<PayoutDto> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class GrowthViewModel @Inject constructor(
    private val repo: GrowthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(GrowthUiState())
    val state: StateFlow<GrowthUiState> = _state

    fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            var error: String? = null
            val referrals = when (val r = repo.myReferrals()) {
                is ApiResult.Success -> r.data
                is ApiResult.Error -> { error = r.message; emptyList() }
            }
            val payouts = when (val r = repo.myPayouts()) {
                is ApiResult.Success -> r.data
                is ApiResult.Error -> { if (error == null) error = r.message; emptyList() }
            }
            _state.value = _state.value.copy(loading = false, referrals = referrals, payouts = payouts, error = error)
        }
    }

    fun redeem(code: String) {
        if (code.isBlank()) return
        _state.value = _state.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.redeemReferral(code.trim())) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, message = "Referral redeemed")
                    load()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun requestPayout(amount: Double?) {
        _state.value = _state.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.initiatePayout(amount)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, message = "Payout requested")
                    load()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun clearFeedback() { _state.value = _state.value.copy(error = null, message = null) }
}
