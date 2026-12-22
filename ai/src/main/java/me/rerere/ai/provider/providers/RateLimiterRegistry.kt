package me.rerere.ai.provider.providers

import java.util.concurrent.ConcurrentHashMap

object RateLimiterRegistry {
    private val limiters = ConcurrentHashMap<String, SlidingWindowRateLimiter>()

    fun getOrCreate(key: String, maxRequestsPerMinute: Int): SlidingWindowRateLimiter {
        require(maxRequestsPerMinute > 0) { "maxRequestsPerMinute must be > 0" }

        return limiters.compute(key) { _, existing ->
            if (existing == null || existing.maxRequestsPerMinute != maxRequestsPerMinute) {
                SlidingWindowRateLimiter(maxRequestsPerMinute = maxRequestsPerMinute)
            } else {
                existing
            }
        }!!
    }
}

/**
 * Thread-safe sliding-window request limiter.
 *
 * Keeps request timestamps from the last minute and rejects requests once
 * the configured per-minute limit has been reached.
 */
class SlidingWindowRateLimiter(
    val maxRequestsPerMinute: Int,
) {
    private val requestTimes = java.util.ArrayDeque<Long>()

    init {
        require(maxRequestsPerMinute > 0) { "maxRequestsPerMinute must be > 0" }
    }

    @Synchronized
    fun tryAcquire(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val windowStart = nowMillis - 60_000L
        while (requestTimes.isNotEmpty() && requestTimes.peekFirst() <= windowStart) {
            requestTimes.removeFirst()
        }
        if (requestTimes.size >= maxRequestsPerMinute) return false
        requestTimes.addLast(nowMillis)
        return true
    }
}
