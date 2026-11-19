package com.phonerental.app.data.remote

import com.phonerental.app.data.remote.dto.RefreshRequest
import retrofit2.Response

/**
 * Simple API interface for refreshing tokens.
 * This is separate from ApiService to avoid circular dependency in Hilt.
 */
interface RefreshTokenApi {
    suspend fun refresh(body: RefreshRequest): Response<com.phonerental.app.data.remote.dto.AuthResponse>
}