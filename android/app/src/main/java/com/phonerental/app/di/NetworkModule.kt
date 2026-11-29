package com.phonerental.app.di

import android.os.Build
import com.phonerental.app.BuildConfig
import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.AuthInterceptor
import com.phonerental.app.data.remote.RefreshTokenApi
import com.phonerental.app.data.remote.RetryInterceptor
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.CertificatePinner
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.net.ConnectException
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Volatile
    private var activePhysicalHost: String = "127.0.0.1"

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
                Build.FINGERPRINT.startsWith("unknown") ||
                Build.FINGERPRINT.contains("emulator") ||
                Build.FINGERPRINT.contains("vbox") ||
                Build.FINGERPRINT.contains("genymotion") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK built for") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                Build.HARDWARE.contains("goldfish") ||
                Build.HARDWARE.contains("ranchu") ||
                Build.PRODUCT.contains("sdk") ||
                Build.PRODUCT.contains("vbox86p") ||
                Build.PRODUCT.contains("emulator") ||
                Build.PRODUCT.contains("simulator")
    }

    private fun resolveBaseUrl(): String {
        val configured = BuildConfig.BASE_URL
        return if (!isEmulator() && configured.contains("10.0.2.2")) {
            configured.replace("10.0.2.2", "127.0.0.1")
        } else {
            configured
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
            else HttpLoggingInterceptor.Level.NONE
        }
        val lanHost = BuildConfig.LAN_BASE_URL.toHttpUrlOrNull()?.host
        val hostFailoverInterceptor = Interceptor { chain ->
            val original = chain.request()
            val isLocalDevRequest = original.url.host == "127.0.0.1" ||
                (!lanHost.isNullOrBlank() && original.url.host == lanHost)
            if (!isLocalDevRequest || isEmulator() || lanHost.isNullOrBlank()) {
                return@Interceptor chain.proceed(original)
            }
            val targetHost = activePhysicalHost
            val firstReq = if (original.url.host != targetHost) {
                original.newBuilder()
                    .url(original.url.newBuilder().host(targetHost).build())
                    .build()
            } else {
                original
            }
            try {
                chain.proceed(firstReq)
            } catch (e: IOException) {
                val alternateHost = if (firstReq.url.host == "127.0.0.1") lanHost else "127.0.0.1"
                if (e is ConnectException || firstReq.url.host == "127.0.0.1") {
                    val fallbackReq = firstReq.newBuilder()
                        .url(firstReq.url.newBuilder().host(alternateHost).build())
                        .build()
                    val response = chain.proceed(fallbackReq)
                    activePhysicalHost = alternateHost
                    response
                } else {
                    throw e
                }
            }
        }

        val clientBuilder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(hostFailoverInterceptor)
            .addInterceptor(logging)
            .addInterceptor(RetryInterceptor())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(65, TimeUnit.SECONDS)
            .writeTimeout(65, TimeUnit.SECONDS)

        if (BuildConfig.TLS_PIN_HOST.isNotBlank() && BuildConfig.TLS_PIN_SHA256.isNotBlank()) {
            val pinner = CertificatePinner.Builder()
            BuildConfig.TLS_PIN_SHA256.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { rawPin ->
                    val pin = if (rawPin.startsWith("sha256/")) rawPin else "sha256/$rawPin"
                    pinner.add(BuildConfig.TLS_PIN_HOST.trim(), pin)
                }
            clientBuilder.certificatePinner(pinner.build())
        }

        return clientBuilder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        client: OkHttpClient,
        moshi: Moshi
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(resolveBaseUrl())
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService = retrofit.create(ApiService::class.java)

    @Provides
    @Singleton
    fun provideRefreshTokenApi(retrofit: Retrofit): RefreshTokenApi {
        return object : RefreshTokenApi {
            private val api = retrofit.create(ApiService::class.java)
            override suspend fun refresh(body: com.phonerental.app.data.remote.dto.RefreshRequest) = api.refresh(body)
        }
    }
}