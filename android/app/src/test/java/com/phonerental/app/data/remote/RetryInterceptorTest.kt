package com.phonerental.app.data.remote

import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

class RetryInterceptorTest {

    private class FakeChain(
        private val initialRequest: Request,
        private val outcomes: MutableList<() -> Response>
    ) : Interceptor.Chain {
        var calls = 0
        override fun request(): Request = initialRequest
        override fun proceed(request: Request): Response {
            calls++
            val action = if (outcomes.isNotEmpty()) outcomes.removeAt(0) else outcomes.last()
            return action()
        }
        override fun connection(): Connection? = null
        override fun call(): Call = throw UnsupportedOperationException()
        override fun connectTimeoutMillis(): Int = 1000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 1000
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 1000
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }

    private fun responseFor(req: Request, code: Int): Response =
        Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Status $code")
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()

    @Test
    fun `idempotent GET retries transient 503 and succeeds`() {
        val req = Request.Builder().url("https://example.com/api/v1/listings").get().build()
        val chain = FakeChain(
            req,
            mutableListOf(
                { responseFor(req, 503) },
                { responseFor(req, 200) }
            )
        )
        val res = RetryInterceptor().intercept(chain)
        assertEquals(200, res.code)
        assertEquals(2, chain.calls)
    }

    @Test
    fun `non-idempotent POST does not retry on 503`() {
        val req = Request.Builder()
            .url("https://example.com/api/v1/contracts")
            .post("{}".toRequestBody("application/json".toMediaType()))
            .build()
        val chain = FakeChain(
            req,
            mutableListOf(
                { responseFor(req, 503) },
                { responseFor(req, 200) }
            )
        )
        val res = RetryInterceptor().intercept(chain)
        assertEquals(503, res.code)
        assertEquals(1, chain.calls)
    }

    @Test
    fun `idempotent GET retries IOException and recovers`() {
        val req = Request.Builder().url("https://example.com/api/v1/catalog/phones").get().build()
        val chain = FakeChain(
            req,
            mutableListOf(
                { throw IOException("Transient reset") },
                { responseFor(req, 200) }
            )
        )
        val res = RetryInterceptor().intercept(chain)
        assertEquals(200, res.code)
        assertEquals(2, chain.calls)
    }
}
