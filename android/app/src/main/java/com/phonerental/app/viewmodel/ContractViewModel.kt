package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.ContractDto
import com.phonerental.app.data.remote.dto.ContractPdfResponse
import com.phonerental.app.data.remote.dto.DeliveryAddressDto
import com.phonerental.app.data.remote.dto.EligibilityDto
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.ContractRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContractUiState(
    val contracts: List<ContractDto> = emptyList(),
    val contract: ContractDto? = null,
    val eligibility: EligibilityDto? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val createdContractId: String? = null,
    /** id of the contract the detail screen last finished loading (success or failure). */
    val loadedContractId: String? = null
)

@HiltViewModel
class ContractViewModel @Inject constructor(
    private val contractRepository: ContractRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ContractUiState())
    val state: StateFlow<ContractUiState> = _state

    fun loadContracts(role: String? = null, silent: Boolean = false) {
        _state.value = _state.value.copy(
            loading = !silent,
            error = if (silent) null else _state.value.error
        )
        viewModelScope.launch {
            when (val r = contractRepository.myContracts(role)) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    contracts = r.data,
                    error = null
                )
                is ApiResult.Error -> {
                    // Silent refresh must never nuke a list we already have.
                    _state.value = _state.value.copy(
                        loading = false,
                        error = if (_state.value.contracts.isEmpty()) r.message else null
                    )
                }
            }
        }
    }

    fun loadContract(id: String) {
        _state.value = _state.value.copy(loading = true, error = null, loadedContractId = null)
        viewModelScope.launch {
            when (val r = contractRepository.get(id)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, contract = r.data, loadedContractId = id)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message, loadedContractId = id)
            }
            when (val e = contractRepository.eligibility(id)) {
                is ApiResult.Success -> _state.value = _state.value.copy(eligibility = e.data)
                is ApiResult.Error -> Unit
            }
        }
    }

    fun rent(
        listingId: String,
        startDate: String,
        rentalMonths: Int? = null,
        delivery: DeliveryAddressDto? = null
    ) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = contractRepository.create(listingId, startDate, rentalMonths, delivery)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, createdContractId = r.data.id)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun accept(contractId: String) {
        viewModelScope.launch {
            when (val r = contractRepository.accept(contractId)) {
                is ApiResult.Success -> loadContract(contractId)
                is ApiResult.Error -> _state.value = _state.value.copy(error = r.message)
            }
        }
    }

    fun sell(contractId: String) {
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch {
            when (val r = contractRepository.sell(contractId)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, message = r.data.message ?: "Sold")
                    loadContract(contractId)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun requestBack(contractId: String) {
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch {
            when (val r = contractRepository.requestBack(contractId)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, message = r.data.message ?: "Return initiated")
                    loadContract(contractId)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    suspend fun downloadContractPdf(contractId: String): ContractPdfResponse? {
        return when (val r = contractRepository.downloadContractPdf(contractId)) {
            is ApiResult.Success -> r.data
            is ApiResult.Error -> {
                _state.value = _state.value.copy(error = r.message)
                null
            }
        }
    }

    fun updateDelivery(
        contractId: String,
        delivery: DeliveryAddressDto,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = contractRepository.updateDelivery(contractId, delivery)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, message = "Delivery address updated")
                    loadContracts(silent = true)
                    onComplete(true, "Delivery address updated successfully")
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(loading = false, error = r.message)
                    onComplete(false, r.message)
                }
            }
        }
    }

    fun cancelDelivery(
        contractId: String,
        reason: String = "Cancelled by user",
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = contractRepository.cancelDelivery(contractId, reason)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, message = r.data.message ?: "Order cancelled")
                    loadContracts(silent = true)
                    onComplete(true, r.data.message ?: "Order cancelled successfully")
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(loading = false, error = r.message)
                    onComplete(false, r.message)
                }
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
}
