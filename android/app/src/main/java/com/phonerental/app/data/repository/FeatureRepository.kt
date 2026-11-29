package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.util.JsonLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupportChatRepository @Inject constructor(private val api: ApiService) {

    suspend fun chat(message: String, ticketId: String? = null): ApiResult<SupportChatResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("SupportChatRepository", "Sending chat message", "ticketId" to (ticketId ?: ""))
            val res = api.sendSupportChat(SupportChatRequest(message = message, ticket_id = ticketId))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("SupportChatRepository", "Chat message sent", "ticketId" to res.body()!!.ticket_id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Chat request failed"
                JsonLogger.w("SupportChatRepository", "Chat request failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("SupportChatRepository", "Chat exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun tickets(): ApiResult<List<SupportTicketDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("SupportChatRepository", "Fetching support tickets")
            val res = api.getSupportTickets()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("SupportChatRepository", "Support tickets loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("SupportChatRepository", "Failed to load tickets", "code" to res.code())
                ApiResult.Error("Failed to load tickets", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("SupportChatRepository", "Tickets exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class ComplaintRepository @Inject constructor(private val api: ApiService) {

    suspend fun create(body: CreateComplaintRequest): ApiResult<ComplaintDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ComplaintRepository", "Creating complaint", "category" to body.category)
            val res = api.createComplaint(body)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ComplaintRepository", "Complaint created", "id" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to submit complaint"
                JsonLogger.w("ComplaintRepository", "Create complaint failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ComplaintRepository", "Create complaint exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun myComplaints(): ApiResult<List<ComplaintDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ComplaintRepository", "Fetching my complaints")
            val res = api.getMyComplaints()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("ComplaintRepository", "Complaints loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ComplaintRepository", "Failed to load complaints", "code" to res.code())
                ApiResult.Error("Failed to load complaints", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ComplaintRepository", "My complaints exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun get(id: String): ApiResult<ComplaintDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ComplaintRepository", "Fetching complaint", "id" to id)
            val res = api.getComplaint(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ComplaintRepository", "Complaint fetched", "id" to id)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ComplaintRepository", "Complaint not found", "id" to id, "code" to res.code())
                ApiResult.Error("Complaint not found", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ComplaintRepository", "Get complaint exception", e, "id" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class ChatRepository @Inject constructor(private val api: ApiService) {

    suspend fun createOrGet(contractId: String): ApiResult<ConversationDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ChatRepository", "Creating or getting conversation", "contractId" to contractId)
            val res = api.createConversation(CreateConversationRequest(contractId))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ChatRepository", "Conversation ready", "conversationId" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Could not open chat"
                JsonLogger.w("ChatRepository", "Create conversation failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ChatRepository", "Create conversation exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun conversations(): ApiResult<List<ConversationDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ChatRepository", "Fetching conversations")
            val res = api.listConversations()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("ChatRepository", "Conversations loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ChatRepository", "Failed to load conversations", "code" to res.code())
                ApiResult.Error("Failed to load conversations", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ChatRepository", "Conversations exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun messages(conversationId: String): ApiResult<List<MessageDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ChatRepository", "Fetching messages", "conversationId" to conversationId)
            val res = api.getMessages(conversationId)
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("ChatRepository", "Messages loaded", "count" to count, "conversationId" to conversationId)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ChatRepository", "Failed to load messages", "conversationId" to conversationId, "code" to res.code())
                ApiResult.Error("Failed to load messages", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ChatRepository", "Messages exception", e, "conversationId" to conversationId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun send(conversationId: String, text: String): ApiResult<MessageDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ChatRepository", "Sending message", "conversationId" to conversationId)
            val res = api.sendMessage(conversationId, SendMessageRequest(text))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ChatRepository", "Message sent", "messageId" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Message failed"
                JsonLogger.w("ChatRepository", "Send message failed", "conversationId" to conversationId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ChatRepository", "Send message exception", e, "conversationId" to conversationId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class FeedbackRepository @Inject constructor(private val api: ApiService) {

    suspend fun submitRating(body: RatingRequest): ApiResult<RatingDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("FeedbackRepository", "Submitting rating", "category" to (body.category ?: ""), "rating" to body.rating)
            val res = api.submitRating(body)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("FeedbackRepository", "Rating submitted", "ratingId" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Rating failed"
                JsonLogger.w("FeedbackRepository", "Rating failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("FeedbackRepository", "Submit rating exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun userRatings(userId: String): ApiResult<UserRatingsResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("FeedbackRepository", "Fetching user ratings", "userId" to userId)
            val res = api.userRatings(userId)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("FeedbackRepository", "User ratings loaded")
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("FeedbackRepository", "Failed to load ratings", "userId" to userId, "code" to res.code())
                ApiResult.Error("Failed to load ratings", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("FeedbackRepository", "User ratings exception", e, "userId" to userId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun createDispute(body: CreateDisputeRequest): ApiResult<DisputeDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("FeedbackRepository", "Creating dispute", "contractId" to body.contract_id)
            val res = api.createDispute(body)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("FeedbackRepository", "Dispute created", "disputeId" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Dispute failed"
                JsonLogger.w("FeedbackRepository", "Dispute failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("FeedbackRepository", "Create dispute exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun myDisputes(): ApiResult<List<DisputeDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("FeedbackRepository", "Fetching my disputes")
            val res = api.myDisputes()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("FeedbackRepository", "Disputes loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("FeedbackRepository", "Failed to load disputes", "code" to res.code())
                ApiResult.Error("Failed to load disputes", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("FeedbackRepository", "My disputes exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class ContractActionsRepository @Inject constructor(private val api: ApiService) {

    suspend fun toggleInsurance(contractId: String, covered: Boolean): ApiResult<InsurancePolicyDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Toggling insurance", "contractId" to contractId, "covered" to covered)
            val res = api.toggleInsurance(InsuranceRequest(contractId, covered))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Insurance toggled", "contractId" to contractId, "covered" to covered)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Insurance update failed"
                JsonLogger.w("ContractActionsRepository", "Insurance toggle failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Toggle insurance exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun extend(contractId: String, months: Int): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Extending contract", "contractId" to contractId, "months" to months)
            val res = api.extendContract(contractId, ExtendRequest(months))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Contract extended", "contractId" to contractId, "months" to months)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Extend failed"
                JsonLogger.w("ContractActionsRepository", "Extend failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Extend exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun earlyReturn(contractId: String): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Early return", "contractId" to contractId)
            val res = api.earlyReturn(contractId)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Early return completed", "contractId" to contractId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Early return failed"
                JsonLogger.w("ContractActionsRepository", "Early return failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Early return exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun checkout(contractId: String, token: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Checkout", "contractId" to contractId)
            val res = api.handoffCheckout(contractId, HandoffRequest(token))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Checkout completed", "contractId" to contractId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Checkout failed"
                JsonLogger.w("ContractActionsRepository", "Checkout failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Checkout exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun checkin(contractId: String, token: String): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Check-in", "contractId" to contractId)
            val res = api.handoffCheckin(contractId, HandoffRequest(token))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Check-in completed", "contractId" to contractId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Check-in failed"
                JsonLogger.w("ContractActionsRepository", "Check-in failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Check-in exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun inspect(contractId: String, grade: String, notes: String?): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Submitting inspection", "contractId" to contractId, "grade" to grade)
            val res = api.submitInspection(contractId, InspectionRequest(grade, notes))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Inspection submitted", "contractId" to contractId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Inspection failed"
                JsonLogger.w("ContractActionsRepository", "Inspection failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Inspect exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getDelivery(contractId: String): ApiResult<ContractDeliveryDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Fetching delivery details", "contractId" to contractId)
            val res = api.getContractDelivery(contractId)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Delivery details fetched", "contractId" to contractId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Delivery details unavailable"
                JsonLogger.w("ContractActionsRepository", "Get delivery failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Get delivery exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateDelivery(contractId: String, address: DeliveryAddressDto): ApiResult<ContractDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Updating delivery address", "contractId" to contractId)
            val res = api.updateContractDelivery(contractId, UpdateContractDeliveryRequest(address))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Delivery address updated", "contractId" to contractId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Address update failed"
                JsonLogger.w("ContractActionsRepository", "Update delivery failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Update delivery exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun cancelDelivery(contractId: String, reason: String?): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ContractActionsRepository", "Cancelling delivery", "contractId" to contractId, "reason" to (reason ?: ""))
            val res = api.cancelContractDelivery(contractId, CancelDeliveryRequest(reason))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ContractActionsRepository", "Delivery cancelled", "contractId" to contractId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Delivery cancellation failed"
                JsonLogger.w("ContractActionsRepository", "Cancel delivery failed", "contractId" to contractId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ContractActionsRepository", "Cancel delivery exception", e, "contractId" to contractId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class GrowthRepository @Inject constructor(private val api: ApiService) {

    suspend fun redeemReferral(code: String): ApiResult<ReferralDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("GrowthRepository", "Redeeming referral", "code" to code)
            val res = api.redeemReferral(RedeemReferralRequest(code))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("GrowthRepository", "Referral redeemed", "referralId" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Referral failed"
                JsonLogger.w("GrowthRepository", "Referral failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("GrowthRepository", "Redeem referral exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun myReferrals(): ApiResult<List<ReferralDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("GrowthRepository", "Fetching my referrals")
            val res = api.myReferrals()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("GrowthRepository", "Referrals loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("GrowthRepository", "Failed to load referrals", "code" to res.code())
                ApiResult.Error("Failed to load referrals", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("GrowthRepository", "My referrals exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun initiatePayout(amount: Double?): ApiResult<PayoutDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("GrowthRepository", "Initiating payout", "amount" to (amount?.toString() ?: "null"))
            val res = api.initiatePayout(PayoutRequest(amount))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("GrowthRepository", "Payout initiated", "payoutId" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Payout failed"
                JsonLogger.w("GrowthRepository", "Payout failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("GrowthRepository", "Initiate payout exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun myPayouts(): ApiResult<List<PayoutDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("GrowthRepository", "Fetching my payouts")
            val res = api.myPayouts()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("GrowthRepository", "Payouts loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("GrowthRepository", "Failed to load payouts", "code" to res.code())
                ApiResult.Error("Failed to load payouts", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("GrowthRepository", "My payouts exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun dashboard(): ApiResult<DashboardDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("GrowthRepository", "Fetching dashboard")
            val res = api.lenderDashboard()
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("GrowthRepository", "Dashboard loaded")
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("GrowthRepository", "Failed to load dashboard", "code" to res.code())
                ApiResult.Error("Failed to load dashboard", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("GrowthRepository", "Dashboard exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun bulkCreate(items: List<CreateListingRequest>): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("GrowthRepository", "Bulk creating listings", "count" to items.size)
            val res = api.bulkCreateListings(BulkListingRequest(items))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("GrowthRepository", "Bulk create completed")
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Bulk upload failed"
                JsonLogger.w("GrowthRepository", "Bulk create failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("GrowthRepository", "Bulk create exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class LegalPagesRepository @Inject constructor(private val api: ApiService) {

    suspend fun get(slug: String): ApiResult<CustomPageDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("LegalPagesRepository", "Fetching legal page", "slug" to slug)
            val res = api.getCustomPage(slug)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("LegalPagesRepository", "Legal page loaded", "slug" to slug)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("LegalPagesRepository", "Page not found", "slug" to slug, "code" to res.code())
                ApiResult.Error("Page not found", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("LegalPagesRepository", "Legal page exception", e, "slug" to slug)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}
