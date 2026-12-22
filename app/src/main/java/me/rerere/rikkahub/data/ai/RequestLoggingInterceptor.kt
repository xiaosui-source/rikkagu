/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.rikkahub.data.ai

import me.rerere.common.android.LogEntry
import me.rerere.common.android.Logging
import me.rerere.rikkahub.utils.DiagnosticRecorder
import okhttp3.Interceptor
import okhttp3.Response
import okio.Buffer
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class RequestLoggingInterceptor : Interceptor {
    companion object {
        private const val MAX_RESPONSE_BODY_LOG_BYTES = 64 * 1024L // 64KB
        // Matches common API key patterns (Bearer tokens, sk- prefixed keys)
        private val API_KEY_PATTERN = Regex(
            "(sk-[A-Za-z0-9_\\-]+|Bearer\\s[A-Za-z0-9_\\-]+)",
            RegexOption.IGNORE_CASE
        )
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val startTime = System.currentTimeMillis()

        val requestHeaders = request.headers.toMap()
        val requestBody = request.body?.let { body ->
            val buffer = Buffer()
            try {
                body.writeTo(buffer)
            } catch (e: Exception) {
                // 某些 body 只能读一次, 读取失败时降级为空, 避免拦截器抛异常阻断请求
                return@let null
            }
            buffer.readUtf8()?.let { sanitizeRequestBody(it) }
        }

        val response: Response
        var error: String? = null

        try {
            response = chain.proceed(request)
        } catch (e: Exception) {
            error = e.message
            DiagnosticRecorder.record(
                "network",
                classifyNetworkFailure(e),
                durationMs = System.currentTimeMillis() - startTime,
            )
            Logging.logRequest(
                LogEntry.RequestLog(
                    tag = "HTTP",
                    url = request.url.toString(),
                    method = request.method,
                    requestHeaders = requestHeaders,
                    requestBody = requestBody,
                    error = error
                )
            )
            throw e
        }

        val durationMs = System.currentTimeMillis() - startTime
        val responseHeaders = response.headers.toMap()
        if (response.code !in 200..299) {
            val event = when (response.code) {
                401, 403 -> "http_authentication_failed"
                408 -> "http_timeout"
                429 -> "http_rate_limited"
                in 500..599 -> "http_server_error"
                else -> "http_request_failed"
            }
            DiagnosticRecorder.record("http", event, httpCode = response.code, durationMs = durationMs)
        }

        // Only log response body for error responses (non-2xx)
        // Successful SSE streaming responses are not logged to avoid huge log entries
        var responseBody: String? = null
        if (response.code !in 200..299) {
            try {
                val peekedBody = response.peekBody(MAX_RESPONSE_BODY_LOG_BYTES)
                val bodyString = peekedBody.string()
                responseBody = sanitizeResponseBody(bodyString)
            } catch (e: Exception) {
                responseBody = "[Failed to read response body: ${e.message}]"
            }
        }

        Logging.logRequest(
            LogEntry.RequestLog(
                tag = "HTTP",
                url = request.url.toString(),
                method = request.method,
                requestHeaders = requestHeaders,
                requestBody = requestBody,
                responseCode = response.code,
                responseHeaders = responseHeaders,
                responseBody = responseBody,
                durationMs = durationMs,
                error = error
            )
        )

        return response
    }

    private fun classifyNetworkFailure(error: Throwable): String {
        val causes = generateSequence(error) { it.cause }.take(8).toList()
        return when {
            causes.any { it is UnknownHostException } -> "dns_resolution_failed"
            causes.any { it is SSLException } -> "tls_handshake_failed"
            causes.any { it is SocketTimeoutException } -> "network_timeout"
            causes.any { it is ConnectException } -> "connection_refused_or_unreachable"
            causes.any { it is IOException } -> "network_io_failed"
            else -> "request_failed"
        }
    }

    private val SENSITIVE_HEADERS = setOf(
        "Authorization", "Proxy-Authorization", "Cookie", "Set-Cookie", "X-Api-Key",
        "Api-Key", "X-Key", "X-API-Key"
    )

    private fun okhttp3.Headers.toMap(): Map<String, String> {
        return names().associate { name ->
            name to (if (name in SENSITIVE_HEADERS) "***REDACTED***" else (get(name) ?: ""))
        }
    }

    /**
     * Sanitize a given request body by masking potential API keys/tokens.
     * Mirrors [sanitizeResponseBody] logic so request bodies (which may carry
     * sensitive content to the LLM endpoint) are also protected.
     */
    private fun sanitizeRequestBody(body: String): String {
        if (body.length > MAX_RESPONSE_BODY_LOG_BYTES.toInt()) {
            return body.take(MAX_RESPONSE_BODY_LOG_BYTES.toInt()) + "...[truncated]"
        }
        return API_KEY_PATTERN.replace(body) { matchResult ->
            matchResult.value.take(10) + "***REDACTED***"
        }
    }

    /**
     * Sanitize response body by masking potential API keys/tokens
     */
    private fun sanitizeResponseBody(body: String): String {
        if (body.length > MAX_RESPONSE_BODY_LOG_BYTES.toInt()) {
            return body.take(MAX_RESPONSE_BODY_LOG_BYTES.toInt()) + "...[truncated]"
        }
        // Mask common API key patterns
        return API_KEY_PATTERN.replace(body) { matchResult ->
            matchResult.value.take(10) + "***REDACTED***"
        }
    }
}
