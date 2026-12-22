/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.ai.util

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Retries at most once for transient HTTP responses to idempotent read requests.
 *
 * Never retries POST/PUT/PATCH/DELETE or event streams. Network I/O failures are left to
 * OkHttp's own retryOnConnectionFailure policy. A Retry-After response is respected by
 * not retrying immediately, and rate limits (429) are never retried here.
 */
class SafeReadRetryInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (!shouldRetryReadRequest(
                method = request.method,
                accept = request.header("Accept"),
                statusCode = response.code,
                retryCount = 0,
                hasRetryAfter = response.header("Retry-After") != null,
            )
        ) {
            return response
        }

        // Release the first response body/connection before making the one safe retry.
        response.close()
        return chain.proceed(request)
    }
}

internal fun shouldRetryReadRequest(
    method: String,
    accept: String?,
    statusCode: Int,
    retryCount: Int,
    hasRetryAfter: Boolean,
): Boolean {
    if (retryCount >= 1 || hasRetryAfter) return false
    if (method != "GET" && method != "HEAD") return false
    if (accept?.contains("text/event-stream", ignoreCase = true) == true) return false
    return statusCode == 408 || statusCode == 425 ||
        statusCode == 502 || statusCode == 503 || statusCode == 504
}
