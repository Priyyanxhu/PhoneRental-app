package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.util.JsonLogger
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
            JsonLogger.d("ContractRepository", "Creating contract", "listingId" to listingId, "startDate" to startDate)
            val res = api.createContract(
                CreateContractRequest(
                    listing_id = listingId,
                    start_date = startDate,
                    rental_months = rentalMonths,
                    delivery = delivery
                )
            )
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Contract created", "contractId" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to create contract"
                JsonLogger.w("ContractRepository", "Create contract failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Create contract exception", "listingId" to listingId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun myContracts(role: String?): ApiResult<List<ContractDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Fetching contracts", "role" to (role ?: ""))
            val res = api.myContracts(role)
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("ContractRepository", "Contracts loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ContractRepository", "Failed to load contracts", "code" to res.code())
                ApiResult.Error("Failed to load contracts", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "My contracts exception")
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun get(id: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Fetching contract", "id" to id)
            val res = api.getContract(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Contract fetched", "id" to id)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ContractRepository", "Contract not found", "id" to id, "code" to res.code())
                ApiResult.Error("Contract not found", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Get contract exception", "id" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun eligibility(id: String): ApiResult<EligibilityDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Checking eligibility", "contractId" to id)
            val res = api.eligibility(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Eligibility checked", "lockInElapsed" to res.body()!!.lockInElapsed)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ContractRepository", "Failed to load eligibility", "contractId" to id, "code" to res.code())
                ApiResult.Error("Failed to load eligibility", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Eligibility exception", "contractId" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun accept(id: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Accepting contract", "contractId" to id)
            val res = api.acceptContract(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Contract accepted", "contractId" to id)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ContractRepository", "Accept failed", "contractId" to id, "code" to res.code())
                ApiResult.Error("Accept failed", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Accept contract exception", "contractId" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun sell(id: String): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Selling to renter", "contractId" to id)
            val res = api.sellToRenter(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Sell to renter completed", "contractId" to id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Sell failed"
                JsonLogger.w("ContractRepository", "Sell failed", "contractId" to id, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Sell contract exception", "contractId" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun requestBack(id: String): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Requesting phone back", "contractId" to id)
            val res = api.requestPhoneBack(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Phone back requested", "contractId" to id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Return request failed"
                JsonLogger.w("ContractRepository", "Return request failed", "contractId" to id, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Request back exception", "contractId" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun downloadContractPdf(id: String): ApiResult<ContractPdfResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Downloading contract PDF", "contractId" to id)
            val res = api.downloadContractPdf(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Contract PDF downloaded", "contractId" to id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to download contract PDF"
                JsonLogger.w("ContractRepository", "Download contract PDF failed", "contractId" to id, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Download contract PDF exception", "contractId" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getDelivery(id: String): ApiResult<ContractDeliveryDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Fetching delivery details", "contractId" to id)
            val res = api.getContractDelivery(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Delivery details fetched", "contractId" to id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to get delivery details"
                JsonLogger.w("ContractRepository", "Get delivery failed", "contractId" to id, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Get delivery exception", "contractId" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateDelivery(id: String, delivery: DeliveryAddressDto): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Updating delivery address", "contractId" to id)
            val res = api.updateContractDelivery(id, UpdateContractDeliveryRequest(delivery))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Delivery address updated", "contractId" to id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to update address"
                JsonLogger.w("ContractRepository", "Update delivery failed", "contractId" to id, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Update delivery exception", "contractId" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun cancelDelivery(id: String, reason: String = "Cancelled by user"): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractRepository", "Cancelling delivery", "contractId" to id, "reason" to reason)
            val res = api.cancelContractDelivery(id, CancelDeliveryRequest(reason))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractRepository", "Delivery cancelled", "contractId" to id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to cancel delivery"
                JsonLogger.w("ContractRepository", "Cancel delivery failed", "contractId" to id, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractRepository", e, "Cancel delivery exception", "contractId" to id)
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
            JsonLogger.d("PaymentRepository", "Initiating payment", "contractId" to contractId, "amount" to amount)
            val res = api.initiatePayment(InitiatePaymentRequest(contractId, amount, transactionId))
            val body = res.body()
            if (res.isSuccessful && body != null) {
                JsonLogger.i("PaymentRepository", "Payment initiated", "orderId" to body.order_id)
                ApiResult.Success(body)
            } else {
                val error = errorMessage(res.errorBody()?.string()) ?: "Unable to start payment"
                JsonLogger.w("PaymentRepository", "Initiate payment failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("PaymentRepository", e, "Initiate payment exception", "contractId" to contractId)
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
            JsonLogger.d("PaymentRepository", "Verifying payment", "orderId" to orderId, "paymentId" to paymentId)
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
                JsonLogger.i("PaymentRepository", "Payment verified", "orderId" to orderId)
                ApiResult.Success(body)
            } else {
                val error = body?.error ?: errorMessage(res.errorBody()?.string()) ?: "Payment verification failed"
                JsonLogger.w("PaymentRepository", "Payment verification failed", "orderId" to orderId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("PaymentRepository", e, "Verify payment exception", "orderId" to orderId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun history(): ApiResult<List<PaymentDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("PaymentRepository", "Fetching payment history")
            val res = api.myPayments()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("PaymentRepository", "Payment history loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                val error = errorMessage(res.errorBody()?.string()) ?: "Failed to load payments"
                JsonLogger.w("PaymentRepository", "Payment history failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("PaymentRepository", e, "Payment history exception")
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun myLeasedDevices(): ApiResult<List<MyLeasedDeviceDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("PaymentRepository", "Fetching leased devices with return window")
            val res = api.getMyLeasedDevices()
            if (res.isSuccessful && res.body() != null) {
                ApiResult.Success(res.body()!!)
            } else {
                val error = errorMessage(res.errorBody()?.string()) ?: "Failed to load leased devices"
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("PaymentRepository", e, "Leased devices exception")
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateDeviceReturnAddress(
        deviceId: String,
        request: UpdateDeviceReturnAddressRequest
    ): ApiResult<UpdateDeviceReturnAddressResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("PaymentRepository", "Updating return address", "deviceId" to deviceId)
            val res = api.updateMyDeviceReturnAddress(deviceId, request)
            val body = res.body()
            if (res.isSuccessful && body != null && body.success) {
                ApiResult.Success(body)
            } else {
                val error = body?.error ?: errorMessage(res.errorBody()?.string()) ?: "Failed to update return address"
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("PaymentRepository", e, "Update return address exception", "deviceId" to deviceId)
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

    suspend fun getDefaultAddress(): ApiResult<DeliveryAddressDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getDefaultDeliveryAddress()
            if (res.isSuccessful && res.body() != null) {
                ApiResult.Success(res.body()!!)
            } else {
                ApiResult.Error(errorMessage(res.errorBody()?.string()) ?: "No saved address", res.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun saveDefaultAddress(address: DeliveryAddressDto): ApiResult<DeliveryAddressDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateDefaultDeliveryAddress(address)
            if (res.isSuccessful && res.body()?.delivery_address != null) {
                ApiResult.Success(res.body()!!.delivery_address!!)
            } else {
                val error = res.body()?.error ?: errorMessage(res.errorBody()?.string()) ?: "Unable to save delivery address"
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun createShipment(body: CreateShipmentRequest): ApiResult<CreateShipmentResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("DeliveryRepository", "Creating shipment", "bookingId" to body.bookingId)
            val res = api.createShipment(body)
            if (res.isSuccessful && res.body() != null) {
                val body = res.body()!!
                JsonLogger.i("DeliveryRepository", "Shipment created", "shipmentId" to (body.shipmentId?.toString() ?: ""))
                ApiResult.Success(body)
            } else {
                val error = errorMessage(res.errorBody()?.string()) ?: "Unable to schedule Shiprocket delivery"
                JsonLogger.w("DeliveryRepository", "Create shipment failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("DeliveryRepository", "Create shipment exception", e, "bookingId" to body.bookingId)
            ApiResult.Error(e.message ?: "Network error while scheduling delivery")
        }
    }

    suspend fun track(waybill: String): ApiResult<DeliveryTrackResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("DeliveryRepository", "Tracking delivery", "waybill" to waybill)
            val res = api.trackDelivery(waybill)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("DeliveryRepository", "Delivery tracked", "waybill" to waybill)
                ApiResult.Success(res.body()!!)
            } else {
                val error = errorMessage(res.errorBody()?.string()) ?: "Tracking unavailable"
                JsonLogger.w("DeliveryRepository", "Tracking failed", "waybill" to waybill, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("DeliveryRepository", "Track delivery exception", e, "waybill" to waybill)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun serviceability(pincode: String): ApiResult<ServiceabilityResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("DeliveryRepository", "Checking serviceability", "pincode" to pincode)
            val res = api.checkServiceability(pincode)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("DeliveryRepository", "Serviceability checked", "pincode" to pincode)
                ApiResult.Success(res.body()!!)
            } else {
                val error = errorMessage(res.errorBody()?.string()) ?: "Serviceability check failed"
                JsonLogger.w("DeliveryRepository", "Serviceability check failed", "pincode" to pincode, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("DeliveryRepository", "Serviceability exception", e, "pincode" to pincode)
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
