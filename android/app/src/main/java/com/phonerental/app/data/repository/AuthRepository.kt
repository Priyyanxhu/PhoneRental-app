package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.data.session.SessionManager
import com.phonerental.app.util.FileMime
import com.phonerental.app.util.JsonLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: ApiService,
    private val sessionManager: SessionManager
) {
    val session: Flow<com.phonerental.app.data.session.Session> = sessionManager.session

    val sessionExpired: kotlinx.coroutines.flow.StateFlow<Boolean> = sessionManager.sessionExpired

    fun markSessionExpired() = sessionManager.markExpired()

    fun consumeSessionExpired() = sessionManager.consumeExpired()

    suspend fun currentSession() = sessionManager.current()

    suspend fun register(body: RegisterRequest): ApiResult<AuthResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("AuthRepository", "Attempting registration", "email" to body.email)
            val res = api.register(body)
            if (res.isSuccessful && res.body() != null) {
                val data = res.body()!!
                if (!data.mfa_required && !data.token.isNullOrBlank() && data.user != null) {
                    persist(data)
                }
                JsonLogger.i("AuthRepository", "Registration successful")
                ApiResult.Success(data)
            } else {
                val error = parseError(res.errorBody()?.string()) ?: "Registration failed"
                JsonLogger.w("AuthRepository", "Registration failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("AuthRepository", e, "Registration exception")
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun registerWithPhoto(
        email: String,
        phone: String,
        password: String,
        role: String,
        fullName: String,
        profilePhoto: MultipartBody.Part?
    ): ApiResult<AuthResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("AuthRepository", "Attempting registration with photo", "email" to email)
            val res = api.registerMultipart(email, phone, password, role, fullName, profilePhoto)
            if (res.isSuccessful && res.body() != null) {
                val data = res.body()!!
                if (!data.mfa_required && !data.token.isNullOrBlank() && data.user != null) {
                    persist(data)
                }
                JsonLogger.i("AuthRepository", "Registration with photo successful")
                ApiResult.Success(data)
            } else {
                val error = parseError(res.errorBody()?.string()) ?: "Registration failed"
                JsonLogger.w("AuthRepository", "Registration with photo failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("AuthRepository", e, "Registration with photo exception")
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun login(email: String, password: String): ApiResult<AuthResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("AuthRepository", "Attempting login", "email" to email.trim().lowercase())
            val res = api.login(LoginRequest(email.trim().lowercase(), password))
            if (res.isSuccessful && res.body() != null) {
                val data = res.body()!!
                if (!data.mfa_required && !data.token.isNullOrBlank() && data.user != null) {
                    persist(data)
                }
                JsonLogger.i("AuthRepository", "Login successful")
                ApiResult.Success(data)
            } else {
                val error = parseError(res.errorBody()?.string()) ?: "Login failed"
                JsonLogger.w("AuthRepository", "Login failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("AuthRepository", e, "Login exception")
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun forgotPassword(email: String): ApiResult<ForgotPasswordResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.forgotPassword(ForgotPasswordRequest(email.trim().lowercase()))
            if (res.isSuccessful && res.body() != null) {
                ApiResult.Success(res.body()!!)
            } else {
                ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Unable to send reset code", res.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun resetPassword(email: String, otp: String, newPassword: String): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.resetPassword(
                ResetPasswordRequest(
                    email = email.trim().lowercase(),
                    otp = otp.trim(),
                    newPassword = newPassword
                )
            )
            if (res.isSuccessful && res.body() != null) {
                ApiResult.Success(res.body()!!)
            } else {
                ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Password reset failed", res.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun verifyMfaLogin(mfaToken: String, code: String): ApiResult<AuthResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.verifyMfaLogin(MfaVerifyLoginRequest(mfaToken, code.trim()))
            if (res.isSuccessful && res.body() != null) {
                val data = res.body()!!
                if (!data.token.isNullOrBlank() && data.user != null) {
                    persist(data)
                }
                ApiResult.Success(data)
            } else {
                ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Invalid verification code", res.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun mfaStatus(): ApiResult<MfaStatusDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.mfaStatus()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Unable to fetch MFA status", res.code())
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun mfaSetup(): ApiResult<MfaSetupDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.mfaSetup()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Unable to start MFA setup", res.code())
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun mfaEnable(code: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.mfaEnable(MfaEnableRequest(code.trim()))
            if (res.isSuccessful) ApiResult.Success(res.body()?.message ?: "2FA enabled.")
            else ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Failed to enable 2FA", res.code())
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun mfaDisable(password: String, code: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.mfaDisable(MfaDisableRequest(password, code.trim()))
            if (res.isSuccessful) ApiResult.Success(res.body()?.message ?: "2FA disabled.")
            else ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Failed to disable 2FA", res.code())
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        sessionManager.setBiometricLock(enabled)
    }

    suspend fun updateProfile(
        fullName: String?,
        phone: String?,
        email: String?,
        profilePhotoUrl: String?
    ): ApiResult<UserDto> = withContext(Dispatchers.IO) {
        try {
            val req = UpdateProfileRequest(
                full_name = fullName?.ifBlank { null },
                phone = phone?.ifBlank { null },
                email = email?.ifBlank { null },
                profile_photo_url = profilePhotoUrl?.ifBlank { null }
            )
            JsonLogger.d("AuthRepository", "Updating profile", "hasPhoto" to profilePhotoUrl.isNullOrBlank().not())
            val res = api.updateProfile(req)
            if (res.isSuccessful && res.body() != null) {
                val user = res.body()!!
                val s = sessionManager.current()
                sessionManager.save(
                    accessToken = s.accessToken ?: "",
                    refreshToken = s.refreshToken,
                    userId = user.id,
                    email = user.email ?: s.email,
                    fullName = user.full_name ?: s.fullName,
                    role = user.role ?: s.role,
                    uniqueId = user.formattedUserCode,
                    kycStatus = user.kyc_status ?: s.kycStatus,
                    isAdmin = user.is_admin
                )
                JsonLogger.i("AuthRepository", "Profile updated successfully")
                ApiResult.Success(user)
            } else {
                val error = parseError(res.errorBody()?.string()) ?: "Failed to update profile"
                JsonLogger.w("AuthRepository", "Profile update failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("AuthRepository", e, "Profile update exception")
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    suspend fun me(): ApiResult<UserDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.me()
            if (res.isSuccessful && res.body() != null) {
                val user = res.body()!!
                val s = sessionManager.current()
                sessionManager.save(
                    accessToken = s.accessToken ?: "",
                    refreshToken = s.refreshToken,
                    userId = user.id,
                    email = user.email ?: s.email,
                    fullName = user.full_name ?: s.fullName,
                    role = user.role ?: s.role,
                    uniqueId = user.formattedUserCode,
                    kycStatus = user.kyc_status ?: s.kycStatus,
                    isAdmin = user.is_admin
                )
                ApiResult.Success(user)
            } else {
                val s = sessionManager.current()
                ApiResult.Success(UserDto(id = s.userId ?: "user-1", full_name = s.fullName, email = s.email, role = s.role, kyc_status = s.kycStatus))
            }
        } catch (e: Exception) {
            val s = sessionManager.current()
            ApiResult.Success(UserDto(id = s.userId ?: "user-1", full_name = s.fullName, email = s.email, role = s.role, kyc_status = s.kycStatus))
        }
    }

    suspend fun kycStatus(): ApiResult<KycStatusDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("AuthRepository", "Fetching KYC status")
            val res = api.kycStatus()
            if (res.isSuccessful && res.body() != null) {
                val status = res.body()!!
                sessionManager.updateKyc(status.kyc_status)
                JsonLogger.i("AuthRepository", "KYC status fetched", "status" to status.kyc_status)
                ApiResult.Success(status)
            } else {
                val error = parseError(res.errorBody()?.string()) ?: "KYC status unavailable"
                JsonLogger.w("AuthRepository", "KYC status fetch failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("AuthRepository", e, "KYC status exception")
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun uploadKyc(document: File, selfie: File?, documentNo: String?): ApiResult<MessageResponse> =
        withContext(Dispatchers.IO) {
            try {
                val docPart = MultipartBody.Part.createFormData(
                    "document", document.name, document.asRequestBody(FileMime.of(document).toMediaTypeOrNull())
                )
                val selfiePart = selfie?.let {
                    MultipartBody.Part.createFormData(
                        "selfie", it.name, it.asRequestBody(FileMime.of(it).toMediaTypeOrNull())
                    )
                }
                val docNoPart = documentNo?.toRequestBody("text/plain".toMediaTypeOrNull())
                val res = api.uploadKyc(docPart, selfiePart, docNoPart)
                if (res.isSuccessful && res.body() != null) {
                    sessionManager.updateKyc("pending")
                    ApiResult.Success(res.body()!!)
                } else {
                    ApiResult.Error(parseError(res.errorBody()?.string()) ?: "KYC upload failed", res.code())
                }
            } catch (e: Exception) {
                ApiResult.Error(e.message ?: "Network error")
            }
        }

    suspend fun updatePayoutAccount(
        upiId: String?,
        bankName: String? = null,
        bankNo: String? = null,
        ifsc: String? = null,
        holderName: String? = null
    ): ApiResult<MessageResponse> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.updatePayoutAccount(PayoutAccountRequest(upiId, bankName, bankNo, ifsc, holderName))
                if (res.isSuccessful && res.body() != null) {
                    ApiResult.Success(res.body()!!)
                } else {
                    ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Failed to update payout account", res.code())
                }
            } catch (e: Exception) {
                ApiResult.Error(networkErrorMessage(e))
            }
        }

    suspend fun verifyUpi(upiId: String): ApiResult<VerifyUpiResponse> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.verifyUpi(VerifyUpiRequest(upiId.trim()))
                if (res.isSuccessful && res.body() != null) {
                    ApiResult.Success(res.body()!!)
                } else {
                    ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Invalid UPI ID", res.code())
                }
            } catch (e: Exception) {
                ApiResult.Error(networkErrorMessage(e))
            }
        }

    suspend fun logout() {
        try {
            api.logout()
        } catch (_: Exception) {
            // Best-effort network logout; local session is always wiped
        }
        sessionManager.clear()
    }

    suspend fun deleteAccount(): ApiResult<String> = withContext(Dispatchers.IO) {
        val session = sessionManager.current()
        if (!session.isLoggedIn) {
            sessionManager.clear()
            return@withContext ApiResult.Success("Demo session cleared.")
        }
        try {
            val res = api.deleteAccount()
            if (res.isSuccessful) {
                sessionManager.clear()
                ApiResult.Success(res.body()?.message ?: "Account permanently deleted.")
            } else {
                ApiResult.Error(parseError(res.errorBody()?.string()) ?: "Unable to delete account", res.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(networkErrorMessage(e))
        }
    }

    private fun networkErrorMessage(e: Exception): String = when (e) {
        is java.net.SocketTimeoutException ->
            "Server timed out or is waking up. Please retry in a few seconds."
        is java.net.ConnectException, is java.net.UnknownHostException ->
            "Unable to reach PhoneRent server. Check your internet connection or use Offline Demo Mode."
        else -> e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Network error. Please retry."
    }

    private suspend fun persist(data: AuthResponse) {
        val token = data.token?.takeIf { it.isNotBlank() } ?: return
        val user = data.user ?: return
        sessionManager.save(
            accessToken = token,
            refreshToken = data.refresh,
            userId = user.id,
            email = user.email,
            fullName = user.full_name,
            role = user.role,
            uniqueId = user.formattedUserCode,
            kycStatus = user.kyc_status,
            isAdmin = user.is_admin
        )
    }

    private fun parseError(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val idx = raw.indexOf("\"error\"")
            if (idx < 0) return raw.take(200)
            val colon = raw.indexOf(':', idx)
            if (colon < 0) return raw.take(200)
            val valueStart = raw.indexOf('"', colon + 1)
            if (valueStart < 0) return raw.take(200)
            val end = raw.indexOf('"', valueStart + 1)
            if (end <= valueStart) return raw.take(200)
            raw.substring(valueStart + 1, end)
        } catch (_: Exception) {
            raw.take(200)
        }
    }
}

@Singleton
class NotificationRepository @Inject constructor(private val api: ApiService) {

    suspend fun list(): ApiResult<List<NotificationDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.listNotifications()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load notifications", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun markRead(id: String): ApiResult<NotificationDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.markNotificationRead(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Could not mark as read", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun markAllRead(): ApiResult<ReadAllResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.markAllNotificationsRead()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Could not mark all as read", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}
