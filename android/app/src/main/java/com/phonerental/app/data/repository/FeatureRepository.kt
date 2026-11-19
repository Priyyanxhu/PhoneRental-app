package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupportChatRepository @Inject constructor(private val api: ApiService) {

    suspend fun chat(message: String, ticketId: String? = null): ApiResult<SupportChatResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.sendSupportChat(SupportChatRequest(message = message, ticket_id = ticketId))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Chat request failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun tickets(): ApiResult<List<SupportTicketDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getSupportTickets()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load tickets", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }
}

@Singleton
class ComplaintRepository @Inject constructor(private val api: ApiService) {

    suspend fun create(body: CreateComplaintRequest): ApiResult<ComplaintDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.createComplaint(body)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Failed to submit complaint", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun myComplaints(): ApiResult<List<ComplaintDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getMyComplaints()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load complaints", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun get(id: String): ApiResult<ComplaintDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getComplaint(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Complaint not found", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }
}

@Singleton
class ChatRepository @Inject constructor(private val api: ApiService) {

    suspend fun createOrGet(contractId: String): ApiResult<ConversationDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.createConversation(CreateConversationRequest(contractId))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Could not open chat", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun conversations(): ApiResult<List<ConversationDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.listConversations()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load conversations", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun messages(conversationId: String): ApiResult<List<MessageDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getMessages(conversationId)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load messages", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun send(conversationId: String, text: String): ApiResult<MessageDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.sendMessage(conversationId, SendMessageRequest(text))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Message failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }
}

@Singleton
class FeedbackRepository @Inject constructor(private val api: ApiService) {

    suspend fun submitRating(body: RatingRequest): ApiResult<RatingDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.submitRating(body)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Rating failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun userRatings(userId: String): ApiResult<UserRatingsResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.userRatings(userId)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load ratings", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun createDispute(body: CreateDisputeRequest): ApiResult<DisputeDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.createDispute(body)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Dispute failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun myDisputes(): ApiResult<List<DisputeDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.myDisputes()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load disputes", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }
}

@Singleton
class ContractActionsRepository @Inject constructor(private val api: ApiService) {

    suspend fun toggleInsurance(contractId: String, covered: Boolean): ApiResult<InsurancePolicyDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.toggleInsurance(InsuranceRequest(contractId, covered))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Insurance update failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun extend(contractId: String, months: Int): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.extendContract(contractId, ExtendRequest(months))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Extend failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun earlyReturn(contractId: String): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.earlyReturn(contractId)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Early return failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun checkout(contractId: String, token: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.handoffCheckout(contractId, HandoffRequest(token))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Checkout failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun checkin(contractId: String, token: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.handoffCheckin(contractId, HandoffRequest(token))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Check-in failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun inspect(contractId: String, grade: String, notes: String?): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.submitInspection(contractId, InspectionRequest(grade, notes))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Inspection failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun getDelivery(contractId: String): ApiResult<ContractDeliveryDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getContractDelivery(contractId)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Delivery details unavailable", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun updateDelivery(contractId: String, address: DeliveryAddressDto): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateContractDelivery(contractId, UpdateContractDeliveryRequest(address))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Address update failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun cancelDelivery(contractId: String, reason: String?): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.cancelContractDelivery(contractId, CancelDeliveryRequest(reason))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Delivery cancellation failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }
}

@Singleton
class GrowthRepository @Inject constructor(private val api: ApiService) {

    suspend fun redeemReferral(code: String): ApiResult<ReferralDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.redeemReferral(RedeemReferralRequest(code))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Referral failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun myReferrals(): ApiResult<List<ReferralDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.myReferrals()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load referrals", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun initiatePayout(amount: Double?): ApiResult<PayoutDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.initiatePayout(PayoutRequest(amount))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Payout failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun myPayouts(): ApiResult<List<PayoutDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.myPayouts()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load payouts", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun dashboard(): ApiResult<DashboardDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.lenderDashboard()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load dashboard", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }

    suspend fun bulkCreate(items: List<CreateListingRequest>): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.bulkCreateListings(BulkListingRequest(items))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Bulk upload failed", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }
}

@Singleton
class LegalPagesRepository @Inject constructor(private val api: ApiService) {

    suspend fun get(slug: String): ApiResult<CustomPageDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getCustomPage(slug)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Page not found", res.code())
        } catch (e: Exception) { ApiResult.Error(e.message ?: "Network error") }
    }
}
