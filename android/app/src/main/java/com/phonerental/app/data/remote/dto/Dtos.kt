package com.phonerental.app.data.remote.dto

import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody

// ---------- Catalog ----------
@JsonClass(generateAdapter = true)
data class PhoneModelDto(
    val id: String,
    val brand: String,
    val model: String,
    val display_name: String? = null,
    val category: String? = null,
    val basePricePerDay: Double? = null,
    val baseMonthlyRent: Double? = null,
    val securityDeposit: Double? = null,
    val image_url: String? = null,
    val imageUrl: String? = null,
    val images: List<String>? = null,
    val ramOptions: List<String>? = null,
    val storageOptions: List<String>? = null,
    val colorOptions: List<String>? = null,
    val launch_year: Int? = null
)

// ---------- Listings ----------
@JsonClass(generateAdapter = true)
data class CreateListingRequest(
    val brand: String,
    val model: String,
    val imei: String,
    val serial_number: String? = null,
    val purchase_date: String,
    val purchase_price: Double,
    val condition_grade: String,
    val base_monthly_rent: Double,
    val rental_months: Int = 5,
    val buyout_price: Double? = null,
    val photos: List<String> = emptyList(),
    val phone_model_id: String? = null,
    val is_manual_entry: Boolean = false,
    val manual_brand: String? = null,
    val manual_model: String? = null,
    val manual_specs: Map<String, String> = emptyMap(),
    val agreement_accepted: Boolean = true,
    val agreement_accepted_at: String? = null,
    val agreement_signer_name: String? = null,
    val pickup_recipient: String? = null,
    val pickup_phone: String? = null,
    val pickup_address: String? = null,
    val pickup_landmark: String? = null,
    val pickup_city: String? = null,
    val pickup_state: String? = null,
    val pickup_pincode: String? = null
)

@JsonClass(generateAdapter = true)
data class ListingDto(
    val id: String,
    val lender_id: String,
    val brand: String,
    val model: String,
    val imei: String,
    val purchase_date: String,
    val purchase_price: Double,
    val condition_grade: String,
    val base_monthly_rent: Double,
    val rental_months: Int = 5,
    val buyout_price: Double? = null,
    val photos: List<String> = emptyList(),
    val box_photo_url: String? = null,
    val invoice_pdf_url: String? = null,
    val box_verification_status: String,
    val is_manual_entry: Boolean = false,
    val status: String,
    // Faulty return booked by PhoneRent (delivery charge collected as COD)
    val return_status: String? = null,
    val return_reason: String? = null,
    val return_waybill: String? = null,
    val return_cod_amount: Double? = null,
    val return_cod_status: String? = null
)

@JsonClass(generateAdapter = true)
data class ProofUploadResponse(
    val message: String? = null,
    val invoice_pdf_url: String? = null,
    val box_photo_url: String? = null,
    val listing: ListingDto? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class RentPreviewRequest(val purchase_date: String, val base_monthly_rent: Double)

@JsonClass(generateAdapter = true)
data class RentPreviewResponse(
    val monthlyRent: Double,
    val ageInMonths: Int,
    val discountApplied: Boolean
)

// ---------- Delivery / tracking ----------
@JsonClass(generateAdapter = true)
data class DeliveryTrackStepDto(
    val title: String,
    val time: String? = null,
    val done: Boolean = true
)

@JsonClass(generateAdapter = true)
data class DeliveryTrackResponse(
    val success: Boolean = false,
    val waybill: String? = null,
    val courier: String? = null,
    val currentStatus: String? = null,
    val statusDescription: String? = null,
    val expectedDelivery: String? = null,
    val timeline: List<DeliveryTrackStepDto> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class ServiceabilityResponse(
    val success: Boolean = false,
    val pincode: String? = null,
    val isServiceable: Boolean? = null,
    val courierPartner: String? = null,
    val estimatedDays: Int? = null,
    val availableCouriersCount: Int? = null,
    val freightCharge: Double? = null,
    val error: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateShipmentRequest(
    val bookingId: String,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String? = null,
    val deliveryAddress: String,
    val landmark: String? = null,
    val city: String,
    val state: String,
    val pincode: String,
    val phoneModel: String,
    val deliveryNotes: String? = null,
    val declaredValue: Double = 1000.0,
    val isReversePickup: Boolean = false,
    val customerUniqueId: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateShipmentResponse(
    val success: Boolean = false,
    val waybill: String? = null,
    val awbCode: String? = null,
    val shipmentId: Long? = null,
    val orderId: String? = null,
    val status: String? = null,
    val carrier: String? = null,
    val pickupScheduledDate: String? = null,
    val trackingUrl: String? = null,
    val estimatedDelivery: String? = null,
    val error: String? = null,
    val message: String? = null
)

// ---------- Contracts ----------
@JsonClass(generateAdapter = true)
data class DeliveryAddressDto(
    val recipient: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val landmark: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pincode: String? = null
)

@JsonClass(generateAdapter = true)
data class ContractDeliveryDto(
    val contract_id: String? = null,
    val status: String? = null,
    val direction: String? = null,
    val recipient: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val landmark: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pincode: String? = null,
    val waybill: String? = null,
    val order_id: String? = null,
    val cancel_reason: String? = null,
    val booked_at: String? = null,
    val updated_at: String? = null,
    val editable: Boolean = false
)

@JsonClass(generateAdapter = true)
data class UpdateContractDeliveryRequest(
    val delivery: DeliveryAddressDto
)

@JsonClass(generateAdapter = true)
data class CancelDeliveryRequest(
    val reason: String? = null
)

@JsonClass(generateAdapter = true)
data class UserDeliveryAddressResponse(
    val success: Boolean = false,
    val delivery_address: DeliveryAddressDto? = null,
    val error: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateContractRequest(
    val listing_id: String,
    val start_date: String,
    val insurance: Boolean? = null,
    val rental_months: Int? = null,
    val delivery: DeliveryAddressDto? = null
)

@JsonClass(generateAdapter = true)
data class ContractDto(
    val id: String,
    val listing_id: String,
    val lender_id: String,
    val renter_id: String,
    val start_date: String,
    val end_date: String? = null,
    val lock_in_end_date: String,
    val monthly_rent: Double,
    val buyout_price: Double? = null,
    val total_paid: Double = 0.0,
    val status: String,
    val handoff_token: String? = null,
    val checked_out_at: String? = null,
    val checked_in_at: String? = null,
    val insurance_covered: Boolean = false,
    val insurance_premium: Double? = null,
    val return_condition_grade: String? = null,
    val waybill: String? = null,
    val brand: String? = null,
    val model: String? = null,
    val delivery_status: String? = null,
    val delivery_recipient: String? = null,
    val delivery_phone: String? = null,
    val delivery_address: String? = null,
    val delivery_landmark: String? = null,
    val delivery_city: String? = null,
    val delivery_state: String? = null,
    val delivery_pincode: String? = null,
    val delivery_waybill: String? = null,
    val delivery_order_id: String? = null,
    val delivery_tracking_url: String? = null,
    val delivery_cancel_reason: String? = null
)

@JsonClass(generateAdapter = true)
data class EligibilityDto(
    val lockInElapsed: Boolean,
    val canLenderRecall: Boolean,
    val canLenderSell: Boolean,
    val remainingMonths: Int,
    val contract_status: String? = null
)

// ---------- Payments ----------
@JsonClass(generateAdapter = true)
data class InitiatePaymentRequest(
    val contract_id: String,
    val amount: Double,
    val transaction_id: String? = null
)

@JsonClass(generateAdapter = true)
data class OrderResponse(
    val order_id: String,
    val amount: Long,
    val currency: String = "INR",
    val key: String? = null,
    val transaction_id: String? = null,
    val payment_session_id: String? = null,
    val payment_url: String? = null,
    val gateway: String? = "cashfree",
    val app_id: String? = null,
    val environment: String? = "sandbox"
)

@JsonClass(generateAdapter = true)
data class VerifyPaymentRequest(
    val order_id: String? = null,
    val payment_id: String? = null,
    val signature: String? = null,
    val transaction_id: String? = null,
    val razorpay_order_id: String? = null,
    val razorpay_payment_id: String? = null,
    val razorpay_signature: String? = null
)

@JsonClass(generateAdapter = true)
data class VerifyPaymentResponse(
    val success: Boolean = false,
    val status: String? = null,
    val transaction_id: String? = null,
    val already_paid: Boolean = false,
    val amount: Double? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class PaymentDto(
    val id: String,
    val contract_id: String,
    val amount: Double,
    val late_fee: Double,
    val due_date: String,
    val paid_at: String? = null,
    val status: String,
    val gateway: String? = null,
    val gateway_order_id: String? = null,
    val gateway_payment_id: String? = null
)

fun PaymentDto.isRentPayable(): Boolean = status == "pending" || status == "late"

@JsonClass(generateAdapter = true)
data class MessageResponse(val message: String? = null, val error: String? = null)

// ---------- Chat ----------
@JsonClass(generateAdapter = true)
data class CreateConversationRequest(val contract_id: String)

@JsonClass(generateAdapter = true)
data class ConversationDto(
    val id: String,
    val contract_id: String,
    val brand: String? = null,
    val model: String? = null,
    val last_message_at: String? = null,
    val updated_at: String? = null
)

@JsonClass(generateAdapter = true)
data class MessageDto(
    val id: String,
    val conversation_id: String,
    val sender_id: String,
    val body: String,
    val created_at: String? = null,
    val sender_name: String? = null
)

@JsonClass(generateAdapter = true)
data class SendMessageRequest(val message: String)

// ---------- Ratings ----------
@JsonClass(generateAdapter = true)
data class RatingRequest(
    val contract_id: String,
    val rating: Int,
    val review: String? = null,
    val category: String? = null
)

@JsonClass(generateAdapter = true)
data class RatingDto(
    val id: String,
    val contract_id: String,
    val rater_id: String,
    val ratee_id: String,
    val rating: Int,
    val review: String? = null,
    val category: String? = null,
    val created_at: String? = null
)

@JsonClass(generateAdapter = true)
data class BannerDto(
    val id: String,
    val title: String? = null,
    val subtitle: String? = null,
    val badge: String? = null,
    val bg_color: String? = null,
    val image_url: String? = null,
    val has_arrow: Boolean = true,
    val link_type: String? = null,
    val link_target: String? = null,
    val is_active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class UserRatingsResponse(
    val ratings: List<RatingDto> = emptyList(),
    val average: Double = 0.0,
    val count: Int = 0
)

// ---------- Disputes ----------
@JsonClass(generateAdapter = true)
data class CreateDisputeRequest(
    val contract_id: String,
    val reason: String,
    val evidence_urls: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DisputeDto(
    val id: String,
    val contract_id: String,
    val raised_by: String,
    val against_id: String,
    val reason: String,
    val evidence_urls: List<String> = emptyList(),
    val status: String,
    val resolution: String? = null,
    val created_at: String? = null
)

// ---------- Insurance / contract actions ----------
@JsonClass(generateAdapter = true)
data class InsuranceRequest(
    val contract_id: String,
    val covered: Boolean,
    val coverage_amount: Double? = null
)

@JsonClass(generateAdapter = true)
data class InsurancePolicyDto(
    val id: String? = null,
    val contract_id: String? = null,
    val coverage_amount: Double? = null,
    val premium_amount: Double? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class ExtendRequest(val months: Int)

@JsonClass(generateAdapter = true)
data class HandoffRequest(val token: String)

@JsonClass(generateAdapter = true)
data class InspectionRequest(val condition_grade: String, val notes: String? = null)

// ---------- Referrals ----------
@JsonClass(generateAdapter = true)
data class RedeemReferralRequest(val code: String)

@JsonClass(generateAdapter = true)
data class ReferralDto(
    val id: String,
    val referrer_id: String,
    val referee_id: String? = null,
    val code: String,
    val status: String,
    val reward_amount: Double = 0.0,
    val created_at: String? = null
)

@JsonClass(generateAdapter = true)
data class PayoutRequest(val amount: Double? = null)

@JsonClass(generateAdapter = true)
data class PayoutAccountRequest(
    val upi_id: String? = null,
    val bank_name: String? = null,
    val bank_account_no: String? = null,
    val ifsc_code: String? = null,
    val account_holder_name: String? = null
)

@JsonClass(generateAdapter = true)
data class VerifyUpiRequest(val upi_id: String)

@JsonClass(generateAdapter = true)
data class VerifyUpiResponse(
    val valid: Boolean = false,
    val upi_id: String? = null,
    val customer_name: String? = null,
    val error: String? = null
)

// ---------- Lender dashboard ----------
@JsonClass(generateAdapter = true)
data class DashboardDto(
    val total_earned: Double = 0.0,
    val collected: Double = 0.0,
    val active_contracts: Int = 0,
    val defaults: DefaultStatsDto = DefaultStatsDto(),
    val buybacks: Int = 0
)

@JsonClass(generateAdapter = true)
data class DefaultStatsDto(val count: Int = 0, val late_fees: Double = 0.0)

// ---------- Bulk listings ----------
@JsonClass(generateAdapter = true)
data class BulkListingRequest(val listings: List<CreateListingRequest>)


@JsonClass(generateAdapter = true)
data class PayoutDto(
    val id: String,
    val lender_id: String,
    val amount: Double,
    val status: String,
    val gateway_ref: String? = null,
    val created_at: String? = null,
    val processed_at: String? = null
)

// ---------- Customer Support & AI Chatbot ----------
@JsonClass(generateAdapter = true)
data class SupportChatRequest(
    val message: String,
    val ticket_id: String? = null,
    val user_name: String? = null,
    val user_email: String? = null,
    val user_phone: String? = null
)

@JsonClass(generateAdapter = true)
data class SupportChatResponse(
    val ticket_id: String,
    val reply: String,
    val intent: String? = null,
    val quickReplies: List<String>? = null,
    val shouldEscalate: Boolean? = null,
    val messages: List<SupportMessageDto>? = null
)

@JsonClass(generateAdapter = true)
data class SupportMessageDto(
    val id: String? = null,
    val ticket_id: String? = null,
    val sender_role: String = "user",
    val sender_name: String = "User",
    val message: String,
    val created_at: String? = null
)

@JsonClass(generateAdapter = true)
data class SupportTicketDto(
    val id: String,
    val user_id: String? = null,
    val user_name: String? = null,
    val subject: String? = null,
    val category: String? = "general",
    val priority: String? = "medium",
    val status: String = "open",
    val escalated: Boolean? = false,
    val created_at: String? = null,
    val updated_at: String? = null
)

// ---------- Complaints & Grievances ----------
@JsonClass(generateAdapter = true)
data class ComplaintDto(
    val id: String,
    val user_id: String? = null,
    val user_name: String? = null,
    val user_email: String? = null,
    val subject: String? = null,
    val category: String? = "general",
    val description: String? = null,
    val priority: String? = "medium",
    val status: String = "submitted",
    val admin_reply: String? = null,
    val image_url: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateComplaintRequest(
    val subject: String,
    val category: String,
    val description: String,
    val priority: String = "medium",
    val image_url: String? = null
)

// ---------- Auth ----------
@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val email: String,
    val phone: String,
    val password: String,
    val role: String,
    val full_name: String
)

// Multipart registration request with optional profile photo
data class RegisterMultipartRequest(
    val email: String,
    val phone: String,
    val password: String,
    val role: String,
    val full_name: String,
    val profilePhoto: MultipartBody.Part? = null
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String,
    val totpCode: String? = null
)

@JsonClass(generateAdapter = true)
data class MfaVerifyLoginRequest(
    val mfa_token: String,
    val code: String
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordResponse(
    val success: Boolean = false,
    val provider: String? = null,
    val delivered: Boolean = false,
    val message: String? = null,
    val devOtp: String? = null
)

@JsonClass(generateAdapter = true)
data class ResetPasswordRequest(
    val email: String,
    val otp: String,
    val newPassword: String
)

@JsonClass(generateAdapter = true)
data class MfaStatusDto(val mfa_enabled: Boolean = false)

@JsonClass(generateAdapter = true)
data class MfaSetupDto(
    val secret: String,
    val otpauth_url: String
)

@JsonClass(generateAdapter = true)
data class MfaEnableRequest(val code: String)

@JsonClass(generateAdapter = true)
data class MfaDisableRequest(val password: String, val code: String)

@JsonClass(generateAdapter = true)
data class RefreshRequest(val refreshToken: String)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequest(
    val full_name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val profile_photo_url: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val user: UserDto? = null,
    val token: String? = null,
    val refresh: String? = null,
    val mfa_required: Boolean = false,
    val mfa_token: String? = null
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String,
    val user_code: String? = null,
    val unique_id: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val full_name: String? = null,
    val role: String? = null,
    val kyc_status: String? = null,
    val kyc_rejection_reason: String? = null,
    val kyc_document_no: String? = null,
    val kyc_document_url: String? = null,
    val kyc_selfie_url: String? = null,
    val kyc_verified_at: String? = null,
    val upi_id: String? = null,
    val bank_name: String? = null,
    val bank_account_no: String? = null,
    val ifsc_code: String? = null,
    val account_holder_name: String? = null,
    val is_admin: Boolean = false,
    val mfa_enabled: Boolean = false,
    val created_at: String? = null,
    val profile_photo_url: String? = null,
    val delivery_recipient: String? = null,
    val delivery_phone: String? = null,
    val delivery_address: String? = null,
    val delivery_landmark: String? = null,
    val delivery_city: String? = null,
    val delivery_state: String? = null,
    val delivery_pincode: String? = null
) {
    val formattedUserCode: String
        get() = user_code ?: unique_id ?: ("PR-USR-" + id.take(8).uppercase())
}

@JsonClass(generateAdapter = true)
data class KycStatusDto(
    val kyc_status: String,
    val kyc_rejection_reason: String? = null,
    val kyc_verified_at: String? = null
)

// ---------- Notifications ----------
@JsonClass(generateAdapter = true)
data class NotificationDto(
    val id: String,
    val title: String,
    val body: String? = null,
    val type: String,
    val read_at: String? = null,
    val created_at: String? = null
) {
    val isRead: Boolean get() = read_at != null
}

@JsonClass(generateAdapter = true)
data class ReadAllResponse(val updated: Int = 0)

// ---------- Custom pages / legal documents ----------
@JsonClass(generateAdapter = true)
data class CustomPageDto(
    val id: String? = null,
    val slug: String? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val hero_image_url: String? = null,
    val content: String? = null,
    val cta_text: String? = null,
    val cta_link: String? = null,
    val is_published: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class ContractPdfResponse(
    val contract_id: String,
    val agreement_url: String,
    val signed_at: String? = null,
    val download_name: String? = null,
    val message: String? = null
)

// ---------- Leased Devices & 4-Day Return Address Window ----------
@JsonClass(generateAdapter = true)
data class MyDeviceReturnDestinationDto(
    val recipient: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val landmark: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pincode: String? = null,
    val formatted_address: String? = null,
    val origin_formatted_address: String? = null,
    val is_custom_updated: Boolean = false,
    val updated_at: String? = null,
    val source: String? = null,
    val can_edit: Boolean = false,
    val return_status: String? = null,
    val return_waybill: String? = null
)

@JsonClass(generateAdapter = true)
data class MyDevicePayoutHistoryDto(
    val installment_no: Int = 0,
    val amount: Double = 0.0,
    val due_date: String? = null,
    val paid_date: String? = null,
    val payment_method: String? = null,
    val upi_id: String? = null,
    val utr_number: String? = null,
    val admin_notes: String? = null
)

@JsonClass(generateAdapter = true)
data class MyLeasedDeviceDto(
    val id: String,
    val listing_id: String? = null,
    val contract_code: String? = null,
    val brand: String? = null,
    val model: String? = null,
    val specs: String? = null,
    val imei: String? = null,
    val monthly_rent: Double = 0.0,
    val contract_months: Int = 5,
    val total_contract_amount: Double = 0.0,
    val paid_installments: Int = 0,
    val remaining_installments: Int = 0,
    val total_paid_so_far: Double = 0.0,
    val remaining_amount: Double = 0.0,
    val start_date: String? = null,
    val end_date: String? = null,
    val next_due_date: String? = null,
    val days_remaining_in_agreement: Int = 0,
    val return_window_open: Boolean = false,
    val return_destination: MyDeviceReturnDestinationDto? = null,
    val history: List<MyDevicePayoutHistoryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UpdateDeviceReturnAddressRequest(
    val recipient: String,
    val phone: String,
    val address: String,
    val landmark: String = "",
    val city: String,
    val state: String,
    val pincode: String
)

@JsonClass(generateAdapter = true)
data class UpdateDeviceReturnAddressResponse(
    val success: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val return_destination: MyDeviceReturnDestinationDto? = null
)

