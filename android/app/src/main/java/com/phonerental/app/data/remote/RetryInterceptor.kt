package com.phonerental.app.data.remote

import com.phonerental.app.util.JsonLogger
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Retry interceptor with exponential backoff and jitter.
 * Retries on 5xx server errors, 429 Too Many Requests, and network failures.
 * Max 3 retries with base delay of 500ms, max delay of 8 seconds.
 */
class RetryInterceptor : Interceptor {

    companion object {
        private const val MAX_RETRIES = 3
        private const val BASE_DELAY_MS = 500L
        private const val MAX_DELAY_MS = 8000L
        private val RETRYABLE_CODES = setOf(429, 500, 502, 503, 504)
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        var retryCount = 0

        while (true) {
            try {
                val response = chain.proceed(request)

                // Check if we should retry based on response code
                if (shouldRetry(response.code) && retryCount < MAX_RETRIES && isIdempotentRequest(request)) {
                    response.close()
                    val delay = calculateBackoffDelay(retryCount)
                    JsonLogger.w("RetryInterceptor", "Retrying request", "attempt" to (retryCount + 1), "delayMs" to delay, "code" to response.code, "url" to request.url.toString())
                    Thread.sleep(delay)
                    retryCount++
                    continue
                }

                return response
            } catch (e: Exception) {
                if (shouldRetryOnException(e) && retryCount < MAX_RETRIES && isIdempotentRequest(request)) {
                    val delay = calculateBackoffDelay(retryCount)
                    JsonLogger.w("RetryInterceptor", "Retrying request after exception", "attempt" to (retryCount + 1), "delayMs" to delay, "error" to (e.message ?: ""), "url" to request.url.toString())
                    Thread.sleep(delay)
                    retryCount++
                    continue
                }
                JsonLogger.e("RetryInterceptor", e, "Request failed after retries", "url" to request.url.toString())
                throw e
            }
        }
    }

    private fun shouldRetry(responseCode: Int): Boolean {
        return responseCode in RETRYABLE_CODES
    }

    private fun shouldRetryOnException(e: Exception): Boolean {
        return e is ConnectException ||
               e is SocketTimeoutException ||
               e is IOException
    }

    private fun isIdempotentRequest(request: okhttp3.Request): Boolean {
        val method = request.method
        return method == "GET" || method == "HEAD" || method == "PUT" || method == "DELETE"
    }

    private fun calculateBackoffDelay(retryCount: Int): Long {
        // Exponential backoff: base * 2^retry + jitter
        val exponentialDelay = (BASE_DELAY_MS.toDouble() * Math.pow(2.0, retryCount.toDouble())).toLong()
        val jitter = Random.nextLong(BASE_DELAY_MS)
        val delay = exponentialDelay + jitter
        return delay.coerceAtMost(MAX_DELAY_MS)
    }
}