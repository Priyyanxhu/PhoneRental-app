package com.phonerental.app.data.remote

import com.phonerental.app.data.remote.dto.*
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // ---------- Auth ----------
    @POST("users/register")
    suspend fun register(@Body body: RegisterRequest): Response<AuthResponse>

    @Multipart
    @POST("users/register")
    suspend fun registerMultipart(
        @Part("email") email: String,
        @Part("phone") phone: String,
        @Part("password") password: String,
        @Part("role") role: String,
        @Part("full_name") fullName: String,
        @Part profilePhoto: MultipartBody.Part?
    ): Response<AuthResponse>

    @POST("users/login")
    suspend fun login(@Body body: LoginRequest): Response<AuthResponse>

    @POST("users/forgot-password")
    suspend fun forgotPassword(@Body body: ForgotPasswordRequest): Response<ForgotPasswordResponse>

    @POST("users/reset-password")
    suspend fun resetPassword(@Body body: ResetPasswordRequest): Response<MessageResponse>

    @POST("users/logout")
    suspend fun logout(): Response<MessageResponse>

    @POST("users/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<AuthResponse>

    @POST("users/mfa/verify-login")
    suspend fun verifyMfaLogin(@Body body: MfaVerifyLoginRequest): Response<AuthResponse>

    @GET("users/mfa/status")
    suspend fun mfaStatus(): Response<MfaStatusDto>

    @POST("users/mfa/setup")
    suspend fun mfaSetup(): Response<MfaSetupDto>

    @POST("users/mfa/enable")
    suspend fun mfaEnable(@Body body: MfaEnableRequest): Response<MessageResponse>

    @POST("users/mfa/disable")
    suspend fun mfaDisable(@Body body: MfaDisableRequest): Response<MessageResponse>

    @GET("users/me")
    suspend fun me(): Response<UserDto>

    @PUT("users/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): Response<UserDto>

    @Multipart
    @POST("users/kyc/upload")
    suspend fun uploadKyc(
        @Part document: MultipartBody.Part,
        @Part selfie: MultipartBody.Part?,
        @Part("kyc_document_no") documentNo: okhttp3.RequestBody?
    ): Response<MessageResponse>

    @GET("users/kyc/status")
    suspend fun kycStatus(): Response<KycStatusDto>

    @DELETE("users/me")
    suspend fun deleteAccount(): Response<MessageResponse>

    // ---------- Notifications ----------
    @GET("notifications")
    suspend fun listNotifications(): Response<List<NotificationDto>>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): Response<NotificationDto>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<ReadAllResponse>

    // ---------- Catalog ----------
    @GET("catalog/phones")
    suspend fun searchCatalog(
        @Query("q") query: String?,
        @Query("brand") brand: String? = null,
        @Query("limit") limit: Int = 500,
        @Query("offset") offset: Int = 0
    ): Response<List<PhoneModelDto>>

    @GET("catalog/phones/{id}")
    suspend fun getPhone(@Path("id") id: String): Response<PhoneModelDto>

    // ---------- Listings ----------
    @GET("listings")
    suspend fun listListings(@Query("status") status: String = "active"): Response<List<ListingDto>>

    @GET("banners")
    suspend fun getBanners(): Response<List<BannerDto>>

    @GET("listings/{id}")
    suspend fun getListing(@Path("id") id: String): Response<ListingDto>

    @POST("listings")
    suspend fun createListing(@Body body: CreateListingRequest): Response<ListingDto>

    @Multipart
    @POST("listings/{id}/box-verification")
    suspend fun uploadBoxPhoto(
        @Path("id") listingId: String,
        @Part boxPhoto: MultipartBody.Part
    ): Response<MessageResponse>

    @Multipart
    @POST("listings/{id}/invoice-proof")
    suspend fun uploadInvoiceProof(
        @Path("id") listingId: String,
        @Part invoicePdf: MultipartBody.Part
    ): Response<ProofUploadResponse>

    @POST("listings/{id}/publish")
    suspend fun publishListing(@Path("id") id: String): Response<ListingDto>

    @POST("listings/calculate-rent")
    suspend fun calculateRent(@Body body: RentPreviewRequest): Response<RentPreviewResponse>

    // ---------- Contracts ----------
    @POST("contracts")
    suspend fun createContract(@Body body: CreateContractRequest): Response<ContractDto>

    @GET("contracts")
    suspend fun myContracts(@Query("role") role: String? = null): Response<List<ContractDto>>

    @GET("contracts/{id}")
    suspend fun getContract(@Path("id") id: String): Response<ContractDto>

    @GET("contracts/{id}/eligibility")
    suspend fun eligibility(@Path("id") id: String): Response<EligibilityDto>

    @POST("contracts/{id}/accept")
    suspend fun acceptContract(@Path("id") id: String): Response<ContractDto>

    @POST("contracts/{id}/sell")
    suspend fun sellToRenter(@Path("id") id: String): Response<MessageResponse>

    @POST("contracts/{id}/return")
    suspend fun requestPhoneBack(@Path("id") id: String): Response<MessageResponse>

    // ---------- Payments ----------
    @POST("payments/initiate")
    suspend fun initiatePayment(@Body body: InitiatePaymentRequest): Response<OrderResponse>

    @POST("payments/verify")
    suspend fun verifyPayment(@Body body: VerifyPaymentRequest): Response<VerifyPaymentResponse>

    @GET("payments")
    suspend fun myPayments(): Response<List<PaymentDto>>

    // ---------- Chat ----------
    @POST("conversations")
    suspend fun createConversation(@Body body: CreateConversationRequest): Response<ConversationDto>

    @GET("conversations")
    suspend fun listConversations(): Response<List<ConversationDto>>

    @GET("conversations/{id}/messages")
    suspend fun getMessages(@Path("id") id: String): Response<List<MessageDto>>

    @POST("conversations/{id}/messages")
    suspend fun sendMessage(@Path("id") id: String, @Body body: SendMessageRequest): Response<MessageDto>

    // ---------- Support & AI Chatbot ----------
    @POST("support/chat")
    suspend fun sendSupportChat(@Body body: SupportChatRequest): Response<SupportChatResponse>

    @GET("support/tickets")
    suspend fun getSupportTickets(): Response<List<SupportTicketDto>>

    @GET("support/tickets/{id}")
    suspend fun getSupportTicket(@Path("id") id: String): Response<SupportChatResponse>

    @POST("support/tickets/{id}/messages")
    suspend fun sendTicketMessage(@Path("id") id: String, @Body body: Map<String, String>): Response<SupportMessageDto>

    // ---------- Complaints & Grievances ----------
    @POST("complaints")
    suspend fun createComplaint(@Body body: CreateComplaintRequest): Response<ComplaintDto>

    @GET("complaints")
    suspend fun getMyComplaints(): Response<List<ComplaintDto>>

    @GET("complaints/{id}")
    suspend fun getComplaint(@Path("id") id: String): Response<ComplaintDto>

    // ---------- Ratings ----------
    @POST("ratings")
    suspend fun submitRating(@Body body: RatingRequest): Response<RatingDto>

    @GET("ratings/user/{userId}")
    suspend fun userRatings(@Path("userId") userId: String): Response<UserRatingsResponse>

    // ---------- Disputes ----------
    @POST("disputes")
    suspend fun createDispute(@Body body: CreateDisputeRequest): Response<DisputeDto>

    @GET("disputes/mine")
    suspend fun myDisputes(): Response<List<DisputeDto>>

    // ---------- Insurance ----------
    @POST("insurance")
    suspend fun toggleInsurance(@Body body: InsuranceRequest): Response<InsurancePolicyDto>

    @GET("insurance/mine")
    suspend fun myInsurance(): Response<List<InsurancePolicyDto>>

    // ---------- Contract actions ----------
    @POST("contracts/{id}/extend")
    suspend fun extendContract(@Path("id") id: String, @Body body: ExtendRequest): Response<ContractDto>

    @POST("contracts/{id}/early-return")
    suspend fun earlyReturn(@Path("id") id: String): Response<MessageResponse>

    @POST("contracts/{id}/checkout")
    suspend fun handoffCheckout(@Path("id") id: String, @Body body: HandoffRequest): Response<ContractDto>

    @POST("contracts/{id}/checkin")
    suspend fun handoffCheckin(@Path("id") id: String, @Body body: HandoffRequest): Response<ContractDto>

    @POST("contracts/{id}/inspection")
    suspend fun submitInspection(@Path("id") id: String, @Body body: InspectionRequest): Response<ContractDto>

    @GET("contracts/{id}/pdf")
    suspend fun downloadContractPdf(@Path("id") id: String): Response<ContractPdfResponse>

    // ---------- Doorstep delivery (Shiprocket) ----------
    @GET("contracts/{id}/delivery")
    suspend fun getContractDelivery(@Path("id") id: String): Response<ContractDeliveryDto>

    @PUT("contracts/{id}/delivery")
    suspend fun updateContractDelivery(
        @Path("id") id: String,
        @Body body: UpdateContractDeliveryRequest
    ): Response<ContractDto>

    @HTTP(method = "DELETE", path = "contracts/{id}/delivery", hasBody = true)
    suspend fun cancelContractDelivery(@Path("id") id: String, @Body body: CancelDeliveryRequest): Response<MessageResponse>

    // ---------- Referrals & payouts ----------
    @POST("referrals/redeem")
    suspend fun redeemReferral(@Body body: RedeemReferralRequest): Response<ReferralDto>

    @GET("referrals/mine")
    suspend fun myReferrals(): Response<List<ReferralDto>>

    @POST("payouts/initiate")
    suspend fun initiatePayout(@Body body: PayoutRequest): Response<PayoutDto>

    @GET("payouts/mine")
    suspend fun myPayouts(): Response<List<PayoutDto>>

    @PUT("users/payout-account")
    suspend fun updatePayoutAccount(@Body body: PayoutAccountRequest): Response<MessageResponse>

    @POST("payments/verify-upi")
    suspend fun verifyUpi(@Body body: VerifyUpiRequest): Response<VerifyUpiResponse>

    // ---------- Dashboard & bulk ----------
    @GET("dashboard/lender")
    suspend fun lenderDashboard(): Response<DashboardDto>

    @POST("listings/bulk")
    suspend fun bulkCreateListings(@Body body: BulkListingRequest): Response<MessageResponse>

    // ---------- Delivery & Device Returns ----------
    @GET("users/my-devices")
    suspend fun getMyLeasedDevices(): Response<List<MyLeasedDeviceDto>>

    @PUT("users/my-devices/{id}/return-address")
    suspend fun updateMyDeviceReturnAddress(
        @Path("id") deviceId: String,
        @Body body: UpdateDeviceReturnAddressRequest
    ): Response<UpdateDeviceReturnAddressResponse>

    @GET("users/delivery-address")
    suspend fun getDefaultDeliveryAddress(): Response<DeliveryAddressDto>

    @PUT("users/delivery-address")
    suspend fun updateDefaultDeliveryAddress(@Body body: DeliveryAddressDto): Response<UserDeliveryAddressResponse>

    @POST("delivery/create-shipment")
    suspend fun createShipment(@Body body: CreateShipmentRequest): Response<CreateShipmentResponse>

    @GET("delivery/track/{waybill}")
    suspend fun trackDelivery(@Path("waybill") waybill: String): Response<DeliveryTrackResponse>

    @GET("delivery/serviceability/{pincode}")
    suspend fun checkServiceability(@Path("pincode") pincode: String): Response<ServiceabilityResponse>

    // ---------- Custom pages / legal documents ----------
    @GET("pages/{slug}")
    suspend fun getCustomPage(@Path("slug") slug: String): Response<CustomPageDto>
}
