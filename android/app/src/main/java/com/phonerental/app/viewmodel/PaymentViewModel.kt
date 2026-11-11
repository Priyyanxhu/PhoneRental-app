package com.phonerental.app.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.PaymentDto
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentUiState(
    val payments: List<PaymentDto> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val orderId: String? = null,
    val orderAmount: Long = 0,
    val razorpayKey: String? = null
)

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PaymentUiState())
    val state: StateFlow<PaymentUiState> = _state

    fun loadHistory() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = paymentRepository.history()) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, payments = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun initiate(contractId: String, amount: Double, onReady: (orderId: String, key: String) -> Unit) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = paymentRepository.initiate(contractId, amount)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        orderId = r.data.order_id,
                        orderAmount = r.data.amount,
                        razorpayKey = r.data.key
                    )
                    onReady(r.data.order_id, r.data.key)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }
}
