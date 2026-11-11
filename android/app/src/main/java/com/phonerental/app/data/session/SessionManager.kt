package com.phonerental.app.data.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "session")

data class Session(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val userId: String? = null,
    val email: String? = null,
    val fullName: String? = null,
    val role: String? = null,
    val kycStatus: String? = null,
    val isAdmin: Boolean = false
) {
    val isLoggedIn: Boolean get() = !accessToken.isNullOrBlank()
}

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val keyToken = stringPreferencesKey("access_token")
    private val keyRefresh = stringPreferencesKey("refresh_token")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyEmail = stringPreferencesKey("email")
    private val keyName = stringPreferencesKey("full_name")
    private val keyRole = stringPreferencesKey("role")
    private val keyKyc = stringPreferencesKey("kyc_status")
    private val keyAdmin = stringPreferencesKey("is_admin")

    val session: Flow<Session> = context.dataStore.data.map { p ->
        Session(
            accessToken = p[keyToken],
            refreshToken = p[keyRefresh],
            userId = p[keyUserId],
            email = p[keyEmail],
            fullName = p[keyName],
            role = p[keyRole],
            kycStatus = p[keyKyc],
            isAdmin = p[keyAdmin] == "true"
        )
    }

    suspend fun current(): Session = session.first()

    suspend fun save(
        accessToken: String,
        refreshToken: String?,
        userId: String,
        email: String?,
        fullName: String?,
        role: String?,
        kycStatus: String?,
        isAdmin: Boolean
    ) {
        context.dataStore.edit { p ->
            p[keyToken] = accessToken
            if (refreshToken != null) p[keyRefresh] = refreshToken
            p[keyUserId] = userId
            if (email != null) p[keyEmail] = email
            if (fullName != null) p[keyName] = fullName
            if (role != null) p[keyRole] = role
            if (kycStatus != null) p[keyKyc] = kycStatus
            p[keyAdmin] = isAdmin.toString()
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String?) {
        context.dataStore.edit { p ->
            p[keyToken] = accessToken
            if (refreshToken != null) p[keyRefresh] = refreshToken
        }
    }

    suspend fun updateKyc(status: String) {
        context.dataStore.edit { p -> p[keyKyc] = status }
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }
}
