package me.rerere.ai.util

import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class ErrorParserTest {
    @Test
    fun admissionControl429PreservesRetryMetadata() {
        val body = """{"error":{"message":"Retry shortly.","metadata":{"limit_source":"openrouter_admission_control"}}}"""
        val response = response(
            code = 429,
            body = body,
            headers = mapOf("Retry-After" to "7"),
        )

        val error = response.toHttpException(body)

        assertEquals(429, error.statusCode)
        assertEquals("openrouter_admission_control", error.limitSource)
        assertEquals(7.seconds, error.retryAfter)
        assertEquals("Failed", error.message ?: "Failed")
    }

    @Test
    fun emptyHttpErrorBodyStillProducesStatusMessage() {
        val response = response(code = 503, body = "")
        val error = response.toHttpException("")

        assertEquals(503, error.statusCode)
        assertEquals("HTTP 503", error.message)
    }

    @Test
    fun nonJsonHttpErrorBodyIsKeptForDiagnostics() {
        val body = "<html>Bad Gateway</html>"
        val error = response(code = 502, body = body).toHttpException(body)

        assertEquals(502, error.statusCode)
        assertTrue(error.message!!.contains("HTTP 502"))
        assertTrue(error.message!!.contains(body))
    }

    @Test
    fun sseFailureDoesNotTreatHttpErrorAsNormalCompletion() {
        val body = """{"error":{"message":"Provider unavailable"}}"""
        val error = sseFailure(null, response(code = 503, body = body), body)

        assertTrue(error is HttpException)
        assertEquals(503, (error as HttpException).statusCode)
        assertEquals("Provider unavailable", error.message)
    }

    private fun response(
        code: Int,
        body: String,
        headers: Map<String, String> = emptyMap(),
    ): Response {
        val builder = Response.Builder()
            .request(Request.Builder().url("https://example.com").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("HTTP $code")
            .body(body.toResponseBody("application/json".toMediaType()))
        headers.forEach { (name, value) -> builder.header(name, value) }
        return builder.build()
    }
}
