/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.ai.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeReadRetryInterceptorTest {
    @Test
    fun retriesOnlyIdempotentReadMethods() {
        assertTrue(shouldRetryReadRequest("GET", null, 503, 0, false))
        assertTrue(shouldRetryReadRequest("HEAD", null, 502, 0, false))
        assertFalse(shouldRetryReadRequest("POST", null, 503, 0, false))
        assertFalse(shouldRetryReadRequest("PUT", null, 503, 0, false))
        assertFalse(shouldRetryReadRequest("PATCH", null, 503, 0, false))
        assertFalse(shouldRetryReadRequest("DELETE", null, 503, 0, false))
    }

    @Test
    fun doesNotRetryNonTransientResponsesOrRateLimits() {
        assertFalse(shouldRetryReadRequest("GET", null, 200, 0, false))
        assertFalse(shouldRetryReadRequest("GET", null, 400, 0, false))
        assertFalse(shouldRetryReadRequest("GET", null, 401, 0, false))
        assertFalse(shouldRetryReadRequest("GET", null, 429, 0, false))
        assertFalse(shouldRetryReadRequest("GET", null, 500, 0, false))
    }

    @Test
    fun doesNotRetryEventStreamsOrIgnoreRetryAfter() {
        assertFalse(shouldRetryReadRequest("GET", "text/event-stream", 503, 0, false))
        assertFalse(shouldRetryReadRequest("GET", "application/json, text/event-stream", 503, 0, false))
        assertFalse(shouldRetryReadRequest("GET", null, 503, 0, true))
    }

    @Test
    fun retryIsStrictlyBoundedToOneAttempt() {
        assertFalse(shouldRetryReadRequest("GET", null, 503, 1, false))
    }
}
