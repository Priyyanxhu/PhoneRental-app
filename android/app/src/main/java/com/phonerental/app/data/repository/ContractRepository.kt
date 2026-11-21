package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContractRepository @Inject constructor(private val api: ApiService) {

    suspend fun create(
        listingId: String,
        startDate: String,
        rentalMonths: Int? = null,
        delivery: DeliveryAddressDto? = null
    ): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.createContract(
                CreateContractRequest(
                    listing_id = listingId,
                    start_date = startDate,
                    rental_months = rentalMonths,
                    delivery = delivery
                )
            )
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

    suspend fun downloadContractPdf(id: String): ApiResult<ContractPdfResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.downloadContractPdf(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Failed to download contract PDF", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getDelivery(id: String): ApiResult<ContractDeliveryDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getContractDelivery(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Failed to get delivery details", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateDelivery(id: String, delivery: DeliveryAddressDto): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateContractDelivery(id, UpdateContractDeliveryRequest(delivery))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Failed to update address", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun cancelDelivery(id: String, reason: String = "Cancelled by user"): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.cancelContractDelivery(id, CancelDeliveryRequest(reason))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Failed to cancel delivery", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class PaymentRepository @Inject constructor(private val api: ApiService) {

    suspend fun initiate(
        contractId: String,
        amount: Double,
        transactionId: String? = null
    ): ApiResult<OrderResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.initiatePayment(InitiatePaymentRequest(contractId, amount, transactionId))
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiResult.Success(body)
            } else {
                ApiResult.Error(errorMessage(res.errorBody()?.string()) ?: "Unable to start payment", res.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun verify(
        orderId: String,
        paymentId: String,
        signature: String = "cf_verified",
        transactionId: String? = null
    ): ApiResult<VerifyPaymentResponse> = withContext(Dispatchers.IO) {
        try {
            val req = VerifyPaymentRequest(
                order_id = orderId,
                payment_id = paymentId,
                signature = signature,
                transaction_id = transactionId,
                razorpay_order_id = orderId,
                razorpay_payment_id = paymentId,
                razorpay_signature = signature
            )
            val res = api.verifyPayment(req)
            val body = res.body()
            if (res.isSuccessful && body != null && body.success) {
                ApiResult.Success(body)
            } else {
                ApiResult.Error(
                    body?.error ?: errorMessage(res.errorBody()?.string()) ?: "Payment verification failed",
                    res.code()
                )
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun history(): ApiResult<List<PaymentDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.myPayments()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(errorMessage(res.errorBody()?.string()) ?: "Failed to load payments", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    private fun errorMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return Regex("\"error\"\\s*:\\s*\"([^\"]+)\"").find(raw)?.groupValues?.getOrNull(1) ?: raw.take(180)
    }
}

@Singleton
class DeliveryRepository @Inject constructor(private val api: ApiService) {

    suspend fun createShipment(body: CreateShipmentRequest): ApiResult<CreateShipmentResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.createShipment(body)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(errorMessage(res.errorBody()?.string()) ?: "Unable to schedule Shiprocket delivery", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error while scheduling delivery")
        }
    }

    suspend fun track(waybill: String): ApiResult<DeliveryTrackResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.trackDelivery(waybill)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(errorMessage(res.errorBody()?.string()) ?: "Tracking unavailable", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun serviceability(pincode: String): ApiResult<ServiceabilityResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.checkServiceability(pincode)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(errorMessage(res.errorBody()?.string()) ?: "Serviceability check failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    private fun errorMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(raw)?.groupValues?.getOrNull(1)
            ?: Regex("\"error\"\\s*:\\s*\"([^\"]+)\"").find(raw)?.groupValues?.getOrNull(1)
            ?: raw.take(180)
    }
}
