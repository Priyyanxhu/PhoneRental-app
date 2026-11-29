package com.phonerental.app.data.remote

import com.phonerental.app.data.remote.dto.RefreshRequest
import com.phonerental.app.data.session.SessionManager
import com.phonerental.app.util.JsonLogger
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Attaches the stored JWT to every API request. DataStore keeps the preferences
 * in memory after the first read, so a blocking current() is cheap on OkHttp threads.
 * Also handles automatic token refresh when a 401 is received using OkHttp's Authenticator pattern.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager,
    private val refreshTokenApiProvider: Provider<RefreshTokenApi>
) : Interceptor, okhttp3.Authenticator {

    private val moshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    
    private fun isPublicAuthPath(path: String): Boolean {
        return path.endsWith("/users/login") ||
            path.endsWith("/users/register") ||
            path.endsWith("/users/refresh") ||
            path.endsWith("/users/forgot-password") ||
            path.endsWith("/users/reset-password") ||
            path.endsWith("/users/mfa/verify-login")
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        val skipAuth = isPublicAuthPath(path)

        val token = if (skipAuth) null else runBlocking { sessionManager.current().accessToken }
        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }

        JsonLogger.d("AuthInterceptor", "Outgoing request", "method" to request.method, "url" to request.url.toString())

        val response = chain.proceed(request)

        JsonLogger.d("AuthInterceptor", "Response received", "code" to response.code, "url" to request.url.toString())

        // Only attempt token refresh on 401 for protected endpoints when we had a session
        if (response.code == 401 && !skipAuth) {
            JsonLogger.w("AuthInterceptor", "Received 401, attempting token refresh")
            val authRequest = authenticate(null, response)
            if (authRequest != null) {
                response.close()
                return chain.proceed(authRequest)
            }
        }

        return response
    }

    override fun authenticate(route: okhttp3.Route?, response: Response): Request? {
        if (isPublicAuthPath(response.request.url.encodedPath)) return null

        // Avoid infinite retry loop
        if (responseCount(response) >= 3) {
            JsonLogger.w("AuthInterceptor", "Max retry attempts reached for token refresh")
            return null
        }

        val session = runBlocking { sessionManager.current() }
        val refreshToken = session.refreshToken

        if (refreshToken.isNullOrBlank()) {
            if (!session.accessToken.isNullOrBlank()) {
                JsonLogger.w("AuthInterceptor", "No refresh token available, expiring session")
                sessionManager.markExpired()
                runBlocking { sessionManager.clear() }
            }
            return null
        }

        return try {
            val api = refreshTokenApiProvider.get()
            val refreshResponse = runBlocking {
                api.refresh(RefreshRequest(refreshToken))
            }

            val data = refreshResponse.body()
            if (refreshResponse.isSuccessful && data != null && !data.token.isNullOrBlank()) {
                val user = data.user

                // Save new tokens
                runBlocking {
                    sessionManager.save(
                        accessToken = data.token,
                        refreshToken = data.refresh ?: refreshToken,
                        userId = user?.id ?: (session.userId ?: ""),
                        email = user?.email ?: session.email,
                        fullName = user?.full_name ?: session.fullName,
                        role = user?.role ?: session.role,
                        uniqueId = user?.formattedUserCode ?: session.uniqueId,
                        kycStatus = user?.kyc_status ?: session.kycStatus,
                        isAdmin = user?.is_admin ?: session.isAdmin
                    )
                }

                JsonLogger.i("AuthInterceptor", "Token refresh successful")

                // Return new request with refreshed token
                response.request.newBuilder()
                    .header("Authorization", "Bearer ${data.token}")
                    .build()
            } else {
                JsonLogger.w("AuthInterceptor", "Token refresh failed", "code" to refreshResponse.code())
                sessionManager.markExpired()
                runBlocking { sessionManager.clear() }
                null
            }
        } catch (e: Exception) {
            JsonLogger.e("AuthInterceptor", e, "Token refresh exception")
            sessionManager.markExpired()
            runBlocking { sessionManager.clear() }
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var priorResponse = response.priorResponse
        while (priorResponse != null) {
            result++
            priorResponse = priorResponse.priorResponse
        }
        return result
    }
}