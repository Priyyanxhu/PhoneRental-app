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
                    val (botReply, botQuickReplies) = generateFallbackBotReply(clean)
                    val fallbackMsg = SupportMessageDto(
                        id = "reply_${System.currentTimeMillis()}",
                        sender_role = "admin",
                        sender_name = "PhoneRent Support Desk",
                        message = botReply
                    )
                    _state.value = _state.value.copy(
                        sending = false,
                        error = null,
                        messages = _state.value.messages + fallbackMsg,
                        quickReplies = botQuickReplies
                    )
                }
            }
        }
    }

    private fun generateFallbackBotReply(input: String): Pair<String, List<String>> {
        val text = input.trim().lowercase()
        return when {
            // 1. Available Phones / Catalog Search
            text.contains("available") || text.contains("phone") || text.contains("model") || text.contains("catalog") ||
            text.contains("iphone") || text.contains("samsung") || text.contains("pixel") || text.contains("oneplus") ||
            text.contains("xiaomi") || text.contains("vivo") || text.contains("oppo") || text.contains("realme") ||
            text.contains("nothing") || text.contains("iqoo") || text.contains("poco") || text.contains("rent") ||
            text.contains("mobile") || text.contains("kaise rent kare") -> {
                "📱 **Available Flagship Smartphones & Pricing:**\n\nWe have top flagship smartphones available for instant rental with Zero Deposit:\n• **Apple**: iPhone 15 Pro, iPhone 14 Pro Max, iPhone 13 (from ₹1,800/mo)\n• **Samsung**: Galaxy S24 Ultra, S23, Z Fold 5 (from ₹1,500/mo)\n• **Google**: Pixel 9 Pro, Pixel 8 Pro, Pixel 7a (from ₹1,200/mo)\n• **OnePlus, Xiaomi, Vivo, Oppo, Realme, Nothing & iQOO** (from ₹900/mo)\n\nTap **'Explore'** or **'Devices'** at the bottom to select your favorite device!" to listOf("📱 Available Phones", "💰 30% Age Discount", "📦 Track Delivery")
            }

            // 2. 30% Age Discount & Pricing Rules
            text.contains("30%") || text.contains("discount") || text.contains("age") || text.contains("offer") ||
            text.contains("price") || text.contains("cost") || text.contains("kiraya") || text.contains("rate") || text.contains("paisa") -> {
                "💰 **30% Age Discount & Pricing Policy:**\n\nSmartphones older than 6 months automatically qualify for up to **30% off monthly rent**!\n\n• **6–12 months old**: 15% Rent Discount\n• **12–24 months old**: 30% Rent Discount\n\nAll rentals include 100% Escrow Coverage & Doorstep Delivery!" to listOf("📱 Available Phones", "📦 Track Delivery", "💳 How do Payouts work?")
            }

            // 3. Track Delivery / Shiprocket Courier / Waybill
            text.contains("track") || text.contains("delivery") || text.contains("shipment") || text.contains("courier") ||
            text.contains("awb") || text.contains("shiprocket") || text.contains("kab aayega") || text.contains("where is my phone") ||
            text.contains("kahan hai") || text.contains("dispatch") -> {
                "📦 **Shiprocket Live Delivery Tracking:**\n\nDeliveries take 24–48 hours after audit approval! Track your shipment live:\n\n📱 **Profile → Delivery Tracking** or **My Contracts**\n\nIncludes 100% transit insurance and doorstep OTP verification." to listOf("📦 Track Delivery", "🙋 Talk to Human Support", "📱 Available Phones")
            }

            // 4. UPI Payouts / Lender Earnings
            text.contains("payout") || text.contains("earning") || text.contains("upi") || text.contains("bank") ||
            text.contains("gpay") || text.contains("phonepe") || text.contains("paytm") || text.contains("bhim") ||
            text.contains("paisa kab aayega") || text.contains("rent paid") -> {
                "💳 **Monthly Rent Payouts to UPI ID:**\n\n• Rent payouts are credited directly to your registered **UPI VPA ID** on the **1st of every month**.\n• You can update & NPCI-verify your primary UPI ID anytime from **Profile → Payment Methods & UPI IDs**.\n• Backed by PhoneRent Escrow Trust Guarantee!" to listOf("💳 Payment Methods", "🙋 Talk to Human Support", "📝 File a Complaint")
            }

            // 5. Human Support / Escalation / Call me
            text.contains("human") || text.contains("agent") || text.contains("talk") || text.contains("person") ||
            text.contains("call") || text.contains("support team") || text.contains("baat karni") || text.contains("customer care") -> {
                "🙋‍♂️ **Priority Human Support Desk:**\n\nYour query has been assigned to our Support Desk executive. A team member will review your account and assist you directly within 24 working hours.\n\nYou can also file an official grievance ticket with photo attachments from **Profile → Complaints & Grievances**." to listOf("📝 File a Complaint", "📱 Available Phones", "💳 Payment Methods")
            }

            // 6. Complaints & Grievances
            text.contains("complain") || text.contains("complaint") || text.contains("grievance") || text.contains("issue") ||
            text.contains("shikayat") || text.contains("problem") || text.contains("bad service") -> {
                "📝 **File a Complaint & Grievance:**\n\nYou can file an official complaint ticket with screenshot attachments anytime:\n\n📱 **Profile → Complaints & Grievances**\n\nOur Grievance Redressal team reviews every ticket within **24 working hours**!" to listOf("📝 File a Complaint", "🙋 Talk to Human Support", "📱 Available Phones")
            }

            // 7. Damage & Insurance Protection
            text.contains("damage") || text.contains("insurance") || text.contains("repair") || text.contains("broken") ||
            text.contains("scratch") || text.contains("screen") || text.contains("crack") || text.contains("liquid") || text.contains("water") -> {
                "🛡️ **100% Escrow Damage Protection:**\n\nAll phones rented on PhoneRent are backed by our **₹50 Lakh Escrow Protection Pool**:\n• Covers accidental liquid & screen damage\n• Free doorstep return pickup & replacement\n• Security deposit held safely in bank escrow" to listOf("🛡️ Damage Insurance", "🙋 Talk to Human Support", "📱 Available Phones")
            }

            // 8. 5-Month Lock-in Contract & Returns
            text.contains("5 month") || text.contains("lock-in") || text.contains("lock in") || text.contains("contract") ||
            text.contains("agreement") || text.contains("return") || text.contains("cancel") || text.contains("wapas") -> {
                "📜 **5-Month Phone Lending Contract:**\n\n• **5-Month Mandatory Lock-in**: Renters & Lenders commit to a 5-month term.\n• **Post-Lease Options**: At the end of 5 months, choose (a) Doorstep return, (b) Post-lease buyout, or (c) Renew contract.\n• Read full legal terms anytime in **Profile → Rental Contracts & Agreements**." to listOf("📜 Rental Contracts", "🙋 Talk to Human Support", "📱 Available Phones")
            }

            // 9. KYC & Account Access / Password
            text.contains("kyc") || text.contains("document") || text.contains("aadhaar") || text.contains("pan") ||
            text.contains("verify") || text.contains("login") || text.contains("password") -> {
                "📋 **KYC & Account Help:**\n\n1. Upload a clear Government ID (Aadhaar / PAN) and live selfie from **Profile → Edit Profile / KYC**.\n2. Verification completes in under **5 minutes**.\n3. Trouble signing in? Sign in with your registered email and password, or tap **Forgot Password?** to reset via email." to listOf("📋 KYC Verification", "🙋 Talk to Human Support", "📱 Available Phones")
            }

            // 10. Greetings & Small Talk (English & Hinglish)
            text.startsWith("hi") || text.startsWith("hello") || text.startsWith("hey") || text.contains("namaste") || text.contains("shukriya") || text.contains("thanks") -> {
                "Hello! 👋 Welcome to PhoneRent Customer Assistant. How can I assist you today?\n\n• Browse available smartphones to rent\n• Track your rental delivery or status\n• Understand our 5-month lock-in & 30% age discount\n• Help with UPI payouts or complaints" to listOf("📱 Available Phones", "💰 30% Age Discount", "📦 Track Delivery", "🙋 Talk to Human Support")
            }

            // 11. Catch-all Default Response
            else -> {
                "I'm here to help with all things PhoneRent! You can ask me about:\n\n• **Finding & renting flagship phones**\n• **30% Age Discount & 5-month contract rules**\n• **Tracking Shiprocket delivery & AWB**\n• **UPI payouts & complaint redressal**\n\nWhat would you like to do?" to listOf("📱 Available Phones", "💰 30% Age Discount", "📦 Track Delivery", "🙋 Talk to Human Support")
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
    val refreshing: Boolean = false,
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

    fun load(isRefresh: Boolean = false) {
        _state.value = _state.value.copy(
            loading = !isRefresh && _state.value.complaints.isEmpty(),
            refreshing = isRefresh,
            error = null
        )
        viewModelScope.launch {
            when (val r = repo.myComplaints()) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    complaints = r.data
                )
                is ApiResult.Error -> _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    error = r.message
                )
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
    val createError: String? = null,
    val defaultAddress: DeliveryAddressDto? = null,
    val savingAddress: Boolean = false
)

@HiltViewModel
class DeliveryViewModel @Inject constructor(
    private val repo: DeliveryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DeliveryUiState())
    val state: StateFlow<DeliveryUiState> = _state

    fun loadDefaultAddress() {
        viewModelScope.launch {
            when (val r = repo.getDefaultAddress()) {
                is ApiResult.Success -> _state.value = _state.value.copy(defaultAddress = r.data)
                is ApiResult.Error -> Unit
            }
        }
    }

    fun saveDefaultAddress(
        address: DeliveryAddressDto,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        _state.value = _state.value.copy(savingAddress = true)
        viewModelScope.launch {
            when (val r = repo.saveDefaultAddress(address)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(savingAddress = false, defaultAddress = r.data)
                    onComplete(true, "Default doorstep address saved")
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(savingAddress = false)
                    onComplete(false, r.message)
                }
            }
        }
    }

    fun track(waybill: String, silent: Boolean = false) {
        if (waybill.isBlank()) {
            _state.value = DeliveryUiState(error = "No waybill has been issued for this shipment yet.")
            return
        }
        if (!silent) {
            _state.value = DeliveryUiState(loading = true)
        }
        viewModelScope.launch {
            when (val r = repo.track(waybill)) {
                is ApiResult.Success -> {
                    val data = r.data
                    val hasTrackingData = data.currentStatus != null || data.timeline.isNotEmpty()
                    _state.value = if (data.success || hasTrackingData) {
                        _state.value.copy(loading = false, track = data, error = null)
                    } else if (silent && _state.value.track != null) {
                        // Background refresh failed but we still have a good snapshot.
                        _state.value.copy(loading = false)
                    } else {
                        _state.value.copy(loading = false, error = data.message ?: data.error ?: "Tracking unavailable right now.")
                    }
                }
                is ApiResult.Error -> {
                    _state.value = if (silent && _state.value.track != null) {
                        _state.value.copy(loading = false)
                    } else {
                        _state.value.copy(loading = false, error = r.message)
                    }
                }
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
