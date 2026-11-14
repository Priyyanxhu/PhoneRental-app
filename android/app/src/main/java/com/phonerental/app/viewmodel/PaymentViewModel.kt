package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.PaymentDto
import com.phonerental.app.data.remote.dto.VerifyPaymentResponse
import com.phonerental.app.data.remote.dto.isRentPayable
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentUiState(
    val payments: List<PaymentDto> = emptyList(),
    val contractPayments: List<PaymentDto> = emptyList(),
    val loading: Boolean = false,
    val verifying: Boolean = false,
    val error: String? = null,
    val orderId: String? = null,
    val orderAmount: Long = 0,
    val razorpayKey: String? = null,
    val lastPaidTransactionId: String? = null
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
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, payments = sortPayments(r.data))
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun loadContractPayments(contractId: String) {
        if (contractId.isBlank()) return
        viewModelScope.launch {
            when (val r = paymentRepository.history()) {
                is ApiResult.Success -> {
                    val all = sortPayments(r.data)
                    _state.value = _state.value.copy(
                        payments = all,
                        contractPayments = all.filter { it.contract_id == contractId }
                    )
                }
                is ApiResult.Error -> _state.value = _state.value.copy(error = r.message)
            }
        }
    }

    fun initiate(
        contractId: String,
        amount: Double,
        transactionId: String? = null,
        onReady: (orderId: String, key: String, amountPaise: Long) -> Unit
    ) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = paymentRepository.initiate(contractId, amount, transactionId)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        orderId = r.data.order_id,
                        orderAmount = r.data.amount,
                        razorpayKey = r.data.key
                    )
                    onReady(r.data.order_id, r.data.key, r.data.amount)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun verify(
        orderId: String,
        paymentId: String,
        signature: String,
        onVerified: (VerifyPaymentResponse) -> Unit
    ) {
        _state.value = _state.value.copy(verifying = true, error = null)
        viewModelScope.launch {
            when (val r = paymentRepository.verify(orderId, paymentId, signature)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        verifying = false,
                        lastPaidTransactionId = r.data.transaction_id
                    )
                    onVerified(r.data)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(verifying = false, error = r.message)
                    onVerified(VerifyPaymentResponse(success = false, error = r.message))
                }
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun sortPayments(list: List<PaymentDto>): List<PaymentDto> {
        val payable = list.filter { it.isRentPayable() }.sortedBy { it.due_date }
        val settled = list.filterNot { it.isRentPayable() }.sortedByDescending { it.paid_at ?: it.due_date }
        return payable + settled
    }
}
