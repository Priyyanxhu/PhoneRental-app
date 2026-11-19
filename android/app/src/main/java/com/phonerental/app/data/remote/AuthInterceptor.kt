package com.phonerental.app.data.remote

import com.phonerental.app.data.remote.dto.RefreshRequest
import com.phonerental.app.data.session.SessionManager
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
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { sessionManager.current().accessToken }
        val request = if (!token.isNullOrBlank()) {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }
        val response = chain.proceed(request)

        // If 401, authenticate
        if (response.code == 401) {
            val authRequest = authenticate(null, response)
            if (authRequest != null) {
                response.close()
                return chain.proceed(authRequest)
            }
        }

        return response
    }

    override fun authenticate(route: okhttp3.Route?, response: Response): Request? {
        // Avoid infinite retry loop
        if (responseCount(response) >= 3) return null

        val session = runBlocking { sessionManager.current() }
        val refreshToken = session.refreshToken

        if (refreshToken.isNullOrBlank()) {
            runBlocking { sessionManager.clear() }
            return null
        }

        return try {
            val api = refreshTokenApiProvider.get()
            val refreshResponse = runBlocking {
                api.refresh(RefreshRequest(refreshToken))
            }

            if (refreshResponse.isSuccessful && refreshResponse.body() != null) {
                val data = refreshResponse.body()!!
                val user = data.user

                // Save new tokens
                runBlocking {
                    sessionManager.save(
                        accessToken = data.token ?: "",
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

                // Return new request with refreshed token
                response.request.newBuilder()
                    .header("Authorization", "Bearer ${data.token}")
                    .build()
            } else {
                runBlocking { sessionManager.clear() }
                null
            }
        } catch (e: Exception) {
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