package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.CancellationException
import me.rerere.ai.util.HttpException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

class ProviderRetryTest {
    @Test
    fun openRouterAdmissionTimeoutUsesLongBackoff() {
        val error = admissionTimeout()
        assertEquals(5_000L, providerRetryDelayMillis(error, 1))
        assertEquals(15_000L, providerRetryDelayMillis(error, 2))
        assertEquals(30_000L, providerRetryDelayMillis(error, 3))
        assertNull(providerRetryDelayMillis(error, 4))
    }

    @Test
    fun retryAfterTakesPrecedenceAndIsCapped() {
        assertEquals(
            12_000L,
            providerRetryDelayMillis(admissionTimeout(retryAfter = 12.seconds), 1),
        )
        assertEquals(
            60_000L,
            providerRetryDelayMillis(admissionTimeout(retryAfter = 600.seconds), 2),
        )
    }

    @Test
    fun unrelatedHttpLimitsAreNotRetried() {
        val errors = listOf(
            HttpException("rate limited", statusCode = 429, retryAfter = 1.seconds),
            HttpException("in flight", statusCode = 402, limitSource = "openrouter_in_flight_budget"),
            HttpException("unavailable", statusCode = 503, retryAfter = 1.seconds),
        )
        errors.forEach { assertNull(providerRetryDelayMillis(it, 1)) }
    }

    @Test
    fun ioFailuresKeepExponentialBackoff() {
        val error = IOException("network unavailable")
        assertEquals(1_000L, providerRetryDelayMillis(error, 1))
        assertEquals(2_000L, providerRetryDelayMillis(error, 2))
        assertEquals(4_000L, providerRetryDelayMillis(error, 3))
        assertNull(providerRetryDelayMillis(error, 4))
    }

    @Test
    fun cancellationIsNeverRetried() {
        assertNull(providerRetryDelayMillis(CancellationException("cancelled"), 1))
    }

    private fun admissionTimeout(retryAfter: kotlin.time.Duration? = null) = HttpException(
        message = "could not verify available credits",
        statusCode = 429,
        retryAfter = retryAfter,
        limitSource = "openrouter_admission_control",
    )
}
