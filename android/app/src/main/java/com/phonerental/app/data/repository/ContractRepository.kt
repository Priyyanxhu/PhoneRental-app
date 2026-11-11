package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContractRepository @Inject constructor(private val api: ApiService) {

    suspend fun create(listingId: String, startDate: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.createContract(CreateContractRequest(listingId, startDate))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Failed to create contract", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun myContracts(role: String?): ApiResult<List<ContractDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.myContracts(role)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load contracts", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun get(id: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getContract(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Contract not found", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun eligibility(id: String): ApiResult<EligibilityDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.eligibility(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load eligibility", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun accept(id: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.acceptContract(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Accept failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun sell(id: String): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.sellToRenter(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Sell failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun requestBack(id: String): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.requestPhoneBack(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Return request failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class PaymentRepository @Inject constructor(private val api: ApiService) {

    suspend fun initiate(contractId: String, amount: Double): ApiResult<OrderResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.initiatePayment(InitiatePaymentRequest(contractId, amount))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Payment init failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun history(): ApiResult<List<PaymentDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.myPayments()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load payments", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}
