package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.MyLeasedDeviceDto
import com.phonerental.app.data.remote.dto.OrderResponse
import com.phonerental.app.data.remote.dto.PaymentDto
import com.phonerental.app.data.remote.dto.UpdateDeviceReturnAddressRequest
import com.phonerental.app.data.remote.dto.VerifyPaymentResponse
import com.phonerental.app.data.remote.dto.isRentPayable
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentUiState(
    val payments: List<PaymentDto> = emptyList(),
    val contractPayments: List<PaymentDto> = emptyList(),
    val myDevices: List<MyLeasedDeviceDto> = emptyList(),
    val loading: Boolean = false,
    val updatingReturnAddress: Boolean = false,
    val returnAddressMessage: String? = null,
    val verifying: Boolean = false,
    val error: String? = null,
    val orderId: String? = null,
    val orderAmount: Long = 0,
    val razorpayKey: String? = null,
    val paymentSessionId: String? = null,
    val paymentUrl: String? = null,
    val gateway: String? = "cashfree",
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
            val historyDeferred = async { paymentRepository.history() }
            val devicesDeferred = async { paymentRepository.myLeasedDevices() }
            val historyRes = historyDeferred.await()
            val devicesRes = devicesDeferred.await()

            val updatedPayments = when (historyRes) {
                is ApiResult.Success -> sortPayments(historyRes.data)
                is ApiResult.Error -> _state.value.payments
            }
            val updatedDevices = when (devicesRes) {
                is ApiResult.Success -> devicesRes.data
                is ApiResult.Error -> _state.value.myDevices
            }
            val errMsg = when {
                historyRes is ApiResult.Error && devicesRes is ApiResult.Error -> historyRes.message
                historyRes is ApiResult.Error && updatedDevices.isEmpty() -> historyRes.message
                else -> null
            }

            _state.value = _state.value.copy(
                loading = false,
                payments = updatedPayments,
                myDevices = updatedDevices,
                error = errMsg
            )
        }
    }

    fun updateDeviceReturnAddress(
        deviceId: String,
        request: UpdateDeviceReturnAddressRequest,
        onSuccess: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        _state.value = _state.value.copy(updatingReturnAddress = true, error = null, returnAddressMessage = null)
        viewModelScope.launch {
            when (val r = paymentRepository.updateDeviceReturnAddress(deviceId, request)) {
                is ApiResult.Success -> {
                    val devicesRes = paymentRepository.myLeasedDevices()
                    val refreshedDevices = if (devicesRes is ApiResult.Success) {
                        devicesRes.data
                    } else {
                        _state.value.myDevices.map { d ->
                            if (d.id == deviceId || d.listing_id == deviceId) {
                                d.copy(return_destination = r.data.return_destination ?: d.return_destination)
                            } else {
                                d
                            }
                        }
                    }
                    val msg = r.data.message ?: "Return delivery address updated and synced with admin."
                    _state.value = _state.value.copy(
                        updatingReturnAddress = false,
                        myDevices = refreshedDevices,
                        returnAddressMessage = msg
                    )
                    onSuccess(msg)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(updatingReturnAddress = false, error = r.message)
                    onError(r.message)
                }
            }
        }
    }

    fun clearReturnAddressMessage() {
        _state.value = _state.value.copy(returnAddressMessage = null)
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
        initiateCashfree(contractId, amount, transactionId) { res ->
            onReady(res.order_id, res.key.orEmpty(), res.amount)
        }
    }

    fun initiateCashfree(
        contractId: String,
        amount: Double,
        transactionId: String? = null,
        onReady: (OrderResponse) -> Unit
    ) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = paymentRepository.initiate(contractId, amount, transactionId)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        orderId = r.data.order_id,
                        orderAmount = r.data.amount,
                        razorpayKey = r.data.key,
                        paymentSessionId = r.data.payment_session_id,
                        paymentUrl = r.data.payment_url,
                        gateway = r.data.gateway ?: "cashfree"
                    )
                    onReady(r.data)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun verify(
        orderId: String,
        paymentId: String,
        signature: String = "cf_verified",
        transactionId: String? = null,
        onVerified: (VerifyPaymentResponse) -> Unit
    ) {
        _state.value = _state.value.copy(verifying = true, error = null)
        viewModelScope.launch {
            when (val r = paymentRepository.verify(orderId, paymentId, signature, transactionId)) {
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

    private fun sortPayments(list: List<PaymentDto>): List<PaymentDto> =
        list.sortedWith(
            compareBy<PaymentDto> { if (it.isRentPayable()) 0 else 1 }
                .thenByDescending { it.due_date }
        )
}
