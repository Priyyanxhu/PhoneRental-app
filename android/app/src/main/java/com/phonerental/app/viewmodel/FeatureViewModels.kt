package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.ChatRepository
import com.phonerental.app.data.repository.ComplaintRepository
import com.phonerental.app.data.repository.SupportChatRepository
import com.phonerental.app.data.repository.ContractActionsRepository
import com.phonerental.app.data.repository.DeliveryRepository
import com.phonerental.app.data.repository.FeedbackRepository
import com.phonerental.app.data.repository.LegalPagesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val conversations: List<ConversationDto> = emptyList(),
    val messages: List<MessageDto> = emptyList(),
    val conversationId: String? = null,
    val loading: Boolean = false,
    val sending: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val repo: ChatRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state

    fun loadConversations() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.conversations()) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, conversations = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun openByContract(contractId: String) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.createOrGet(contractId)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, conversationId = r.data.id)
                    loadMessages(r.data.id)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun open(conversationId: String) {
        _state.value = _state.value.copy(conversationId = conversationId)
        loadMessages(conversationId)
    }

    fun loadMessages(conversationId: String) {
        viewModelScope.launch {
            when (val r = repo.messages(conversationId)) {
                is ApiResult.Success -> _state.value = _state.value.copy(messages = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(error = r.message)
            }
        }
    }

    fun send(text: String) {
        val cid = _state.value.conversationId ?: return
        if (text.isBlank()) return
        _state.value = _state.value.copy(sending = true, error = null)
        viewModelScope.launch {
            when (val r = repo.send(cid, text.trim())) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        sending = false,
                        messages = _state.value.messages + r.data
                    )
                }
                is ApiResult.Error -> _state.value = _state.value.copy(sending = false, error = r.message)
            }
        }
    }

    fun clearError() { _state.value = _state.value.copy(error = null) }
}

data class FeedbackUiState(
    val submitting: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val disputes: List<DisputeDto> = emptyList()
)

@HiltViewModel
class FeedbackViewModel @Inject constructor(
    private val repo: FeedbackRepository
) : ViewModel() {

    private val _state = MutableStateFlow(FeedbackUiState())
    val state: StateFlow<FeedbackUiState> = _state

    fun rate(contractId: String, rating: Int, review: String?, category: String?) {
        _state.value = _state.value.copy(submitting = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.submitRating(RatingRequest(contractId, rating, review, category))) {
                is ApiResult.Success -> _state.value = _state.value.copy(submitting = false, message = "Thanks for your rating!")
                is ApiResult.Error -> _state.value = _state.value.copy(submitting = false, error = r.message)
            }
        }
    }

    fun dispute(contractId: String, reason: String) {
        _state.value = _state.value.copy(submitting = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.createDispute(CreateDisputeRequest(contractId, reason))) {
                is ApiResult.Success -> _state.value = _state.value.copy(submitting = false, message = "Dispute submitted. Our team will review it.")
                is ApiResult.Error -> _state.value = _state.value.copy(submitting = false, error = r.message)
            }
        }
    }

    fun loadDisputes() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.myDisputes()) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, disputes = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }
}

data class ContractActionUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val contract: ContractDto? = null,
    val delivery: ContractDeliveryDto? = null,
    val deliveryLoading: Boolean = false
)

@HiltViewModel
class ContractActionsViewModel @Inject constructor(
    private val repo: ContractActionsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ContractActionUiState())
    val state: StateFlow<ContractActionUiState> = _state

    fun toggleInsurance(contractId: String, covered: Boolean) {
        run(contractId) { repo.toggleInsurance(contractId, covered) }
    }

    fun extend(contractId: String, months: Int) {
        run(contractId) { repo.extend(contractId, months) }
    }

    fun earlyReturn(contractId: String) {
        _state.value = _state.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.earlyReturn(contractId)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, message = r.data.message ?: "Early return requested")
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun checkout(contractId: String, token: String) {
        _state.value = _state.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.checkout(contractId, token)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, contract = r.data, message = "Handover confirmed")
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun checkin(contractId: String, token: String) {
        _state.value = _state.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.checkin(contractId, token)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, contract = r.data, message = "Return confirmed")
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun inspect(contractId: String, grade: String, notes: String?) {
        _state.value = _state.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.inspect(contractId, grade, notes)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, contract = r.data, message = "Inspection recorded")
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun clearError() { _state.value = _state.value.copy(error = null, message = null) }

    fun loadDelivery(contractId: String) {
        _state.value = _state.value.copy(deliveryLoading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.getDelivery(contractId)) {
                is ApiResult.Success -> _state.value = _state.value.copy(deliveryLoading = false, delivery = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(deliveryLoading = false)
            }
        }
    }

    fun updateDelivery(contractId: String, address: DeliveryAddressDto) {
        _state.value = _state.value.copy(deliveryLoading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.updateDelivery(contractId, address)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        deliveryLoading = false,
                        contract = r.data,
                        message = r.data.delivery_status?.let { deliveryStatusLabel(it) } ?: "Delivery address updated"
                    )
                    loadDelivery(contractId)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(deliveryLoading = false, error = r.message)
            }
        }
    }

    fun cancelDelivery(contractId: String, reason: String?) {
        _state.value = _state.value.copy(deliveryLoading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = repo.cancelDelivery(contractId, reason)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(deliveryLoading = false, message = "Delivery cancelled")
                    loadDelivery(contractId)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(deliveryLoading = false, error = r.message)
            }
        }
    }

    private fun deliveryStatusLabel(status: String): String = when (status) {
        "booked" -> "Doorstep pickup booked"
        "pending" -> "Booking your doorstep pickup"
        "awaiting_address" -> "Add a complete address to start delivery"
        "booking_failed" -> "Courier unavailable - we'll retry automatically"
        "failed" -> "Courier unavailable - we'll retry automatically"
        "delivered" -> "Delivered"
        "cancelled" -> "Delivery cancelled"
        else -> "Delivery updated"
    }

    private fun run(contractId: String, block: suspend () -> ApiResult<*>) {
        _state.value = _state.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            when (val r = block()) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, message = "Contract updated")
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }
}

data class SupportChatUiState(
    val messages: List<SupportMessageDto> = emptyList(),
    val quickReplies: List<String> = listOf(
        "📱 Available Phones",
        "💰 30% Age Discount",
        "📦 Track Delivery",
        "🛡️ Damage Insurance",
        "💳 How do Payouts work?",
        "📝 File a Complaint",
        "🙋 Talk to Human Support"
    ),
    val ticketId: String? = null,
    val sending: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SupportChatViewModel @Inject constructor(
    private val repo: SupportChatRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SupportChatUiState())
    val state: StateFlow<SupportChatUiState> = _state

    init {
        val welcome = SupportMessageDto(
            id = "welcome",
            sender_role = "admin",
            sender_name = "PhoneRent Support Desk",
            message = "Hello! Welcome to PhoneRent Customer Support. How can we help you today? Ask about renting rules, active deliveries, deposits, or request our support team."
        )
        _state.value = _state.value.copy(messages = listOf(welcome))
    }

    fun sendMessage(text: String) {
        val clean = text.trim()
        if (clean.isBlank() || _state.value.sending) return

        val userMsg = SupportMessageDto(
            id = "user_${System.currentTimeMillis()}",
            sender_role = "user",
            sender_name = "You",
            message = clean
        )
        _state.value = _state.value.copy(
            messages = _state.value.messages + userMsg,
            sending = true,
            error = null
        )

        viewModelScope.launch {
            when (val res = repo.chat(clean, _state.value.ticketId)) {
                is ApiResult.Success -> {
                    val data = res.data
                    val updatedMsgs = if (!data.messages.isNullOrEmpty()) {
                        data.messages
                    } else {
                        _state.value.messages + SupportMessageDto(
                            id = "reply_${System.currentTimeMillis()}",
                            sender_role = "admin",
                            sender_name = "PhoneRent Support Desk",
                            message = data.reply
                        )
                    }
                    _state.value = _state.value.copy(
                        sending = false,
                        ticketId = data.ticket_id,
                        messages = updatedMsgs,
                        quickReplies = data.quickReplies ?: _state.value.quickReplies
                    )
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        sending = false,
                        error = res.message
                    )
                }
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
}

data class ComplaintUiState(
    val complaints: List<ComplaintDto> = emptyList(),
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val justFiledId: String? = null,
    val error: String? = null
)

@HiltViewModel
class ComplaintViewModel @Inject constructor(
    private val repo: ComplaintRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ComplaintUiState())
    val state: StateFlow<ComplaintUiState> = _state

    init {
        load()
    }

    fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.myComplaints()) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, complaints = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun submit(subject: String, category: String, description: String, priority: String = "medium", imageUrl: String? = null) {
        if (subject.isBlank() || description.isBlank()) {
            _state.value = _state.value.copy(error = "Please fill in the subject and description")
            return
        }
        _state.value = _state.value.copy(submitting = true, error = null, justFiledId = null)
        viewModelScope.launch {
            when (val r = repo.create(CreateComplaintRequest(subject.trim(), category, description.trim(), priority, imageUrl))) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        submitting = false,
                        complaints = listOf(r.data) + _state.value.complaints,
                        justFiledId = r.data.id
                    )
                }
                is ApiResult.Error -> _state.value = _state.value.copy(submitting = false, error = r.message)
            }
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(error = null, justFiledId = null)
    }
}

data class DeliveryUiState(
    val loading: Boolean = false,
    val track: DeliveryTrackResponse? = null,
    val error: String? = null,
    val checking: Boolean = false,
    val serviceability: ServiceabilityResponse? = null,
    val serviceabilityError: String? = null,
    val creating: Boolean = false,
    val createdShipment: CreateShipmentResponse? = null,
    val createError: String? = null
)

@HiltViewModel
class DeliveryViewModel @Inject constructor(
    private val repo: DeliveryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DeliveryUiState())
    val state: StateFlow<DeliveryUiState> = _state

    fun track(waybill: String) {
        if (waybill.isBlank()) {
            _state.value = DeliveryUiState(error = "No waybill has been issued for this shipment yet.")
            return
        }
        _state.value = DeliveryUiState(loading = true)
        viewModelScope.launch {
            when (val r = repo.track(waybill)) {
                is ApiResult.Success -> {
                    val data = r.data
                    val hasTrackingData = data.currentStatus != null || data.timeline.isNotEmpty()
                    _state.value = if (data.success || hasTrackingData) {
                        DeliveryUiState(loading = false, track = data)
                    } else {
                        DeliveryUiState(loading = false, error = data.message ?: data.error ?: "Tracking unavailable right now.")
                    }
                }
                is ApiResult.Error -> _state.value = DeliveryUiState(loading = false, error = r.message)
            }
        }
    }

    fun checkServiceability(pincode: String) {
        _state.value = _state.value.copy(checking = true, serviceability = null, serviceabilityError = null)
        viewModelScope.launch {
            when (val r = repo.serviceability(pincode)) {
                is ApiResult.Success -> {
                    val data = r.data
                    _state.value = if (data.success && data.isServiceable != null) {
                        _state.value.copy(checking = false, serviceability = data)
                    } else {
                        _state.value.copy(
                            checking = false,
                            serviceabilityError = data.message ?: data.error ?: "Serviceability check unavailable."
                        )
                    }
                }
                is ApiResult.Error -> _state.value = _state.value.copy(checking = false, serviceabilityError = r.message)
            }
        }
    }

    fun createShipment(request: CreateShipmentRequest) {
        _state.value = _state.value.copy(creating = true, createError = null)
        viewModelScope.launch {
            when (val r = repo.createShipment(request)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        creating = false,
                        createdShipment = r.data,
                        createError = null
                    )
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        creating = false,
                        createError = r.message
                    )
                }
            }
        }
    }

    fun clearCreatedShipment() {
        _state.value = _state.value.copy(createdShipment = null, createError = null)
    }
}

data class LegalPageUiState(
    val loading: Boolean = false,
    val title: String? = null,
    val subtitle: String? = null,
    val content: String? = null,
    val error: String? = null
)

@HiltViewModel
class LegalPageViewModel @Inject constructor(
    private val repo: LegalPagesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LegalPageUiState())
    val state: StateFlow<LegalPageUiState> = _state

    fun load(slug: String) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = repo.get(slug)) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    title = r.data.title,
                    subtitle = r.data.subtitle,
                    content = r.data.content
                )
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }
}
