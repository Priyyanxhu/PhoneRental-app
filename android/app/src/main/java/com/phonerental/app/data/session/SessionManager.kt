package com.phonerental.app.data.session

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    val uniqueId: String? = null,
    val kycStatus: String? = null,
    val isAdmin: Boolean = false,
    val biometricLockEnabled: Boolean = false
) {
    val isLoggedIn: Boolean get() = !accessToken.isNullOrBlank()
}

@Singleton
class SessionManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val keyToken = stringPreferencesKey("access_token")
    private val keyRefresh = stringPreferencesKey("refresh_token")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyEmail = stringPreferencesKey("email")
    private val keyName = stringPreferencesKey("full_name")
    private val keyRole = stringPreferencesKey("role")
    private val keyUniqueId = stringPreferencesKey("unique_id")
    private val keyKyc = stringPreferencesKey("kyc_status")
    private val keyAdmin = stringPreferencesKey("is_admin")
    private val keyBiometric = booleanPreferencesKey("biometric_lock")

    val session: Flow<Session> = context.dataStore.data.map { p ->
        Session(
            accessToken = TokenCipher.decrypt(p[keyToken]),
            refreshToken = TokenCipher.decrypt(p[keyRefresh]),
            userId = TokenCipher.decrypt(p[keyUserId]),
            email = TokenCipher.decrypt(p[keyEmail]),
            fullName = p[keyName],
            role = p[keyRole],
            uniqueId = p[keyUniqueId],
            kycStatus = p[keyKyc],
            isAdmin = p[keyAdmin] == "true",
            biometricLockEnabled = p[keyBiometric] == true
        )
    }

    /**
     * In-memory flag that distinguishes a forced logout (expired/invalid token)
     * from a user-initiated logout, so the UI can explain why the user is back
     * at the login screen instead of silently dropping them there.
     */
    private val _sessionExpired = MutableStateFlow(false)
    val sessionExpired: StateFlow<Boolean> = _sessionExpired

    fun markExpired() {
        _sessionExpired.value = true
    }

    fun consumeExpired() {
        _sessionExpired.value = false
    }

    suspend fun current(): Session = session.first()

    suspend fun save(
        accessToken: String,
        refreshToken: String?,
        userId: String,
        email: String?,
        fullName: String?,
        role: String?,
        uniqueId: String?,
        kycStatus: String?,
        isAdmin: Boolean
    ) {
        context.dataStore.edit { p ->
            p[keyToken] = TokenCipher.encrypt(accessToken)
            if (refreshToken != null) p[keyRefresh] = TokenCipher.encrypt(refreshToken)
            p[keyUserId] = TokenCipher.encrypt(userId)
            if (email != null) p[keyEmail] = TokenCipher.encrypt(email)
            if (fullName != null) p[keyName] = fullName
            if (role != null) p[keyRole] = role
            if (uniqueId != null) p[keyUniqueId] = uniqueId
            if (kycStatus != null) p[keyKyc] = kycStatus
            p[keyAdmin] = isAdmin.toString()
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String?) {
        context.dataStore.edit { p ->
            p[keyToken] = TokenCipher.encrypt(accessToken)
            if (refreshToken != null) p[keyRefresh] = TokenCipher.encrypt(refreshToken)
        }
    }

    suspend fun updateKyc(status: String) {
        context.dataStore.edit { p -> p[keyKyc] = status }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { p -> p[keyBiometric] = enabled }
    }

    suspend fun clear() {
        context.dataStore.edit { p ->
            val bio = p[keyBiometric] ?: false
            p.clear()
            if (bio) p[keyBiometric] = true
        }
    }
}
