/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.common.http

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class SseFlowCancellationTest {
    @Test
    fun cancellingCollectorClosesTheUnderlyingHttpCall() = runBlocking {
        val server = MockWebServer()
        val client = OkHttpClient()
        try {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "text/event-stream")
                    .setChunkedBody("data: hello\n\n", 1)
                    .setBodyDelay(30, TimeUnit.SECONDS)
            )
            server.start()

            val opened = CompletableDeferred<Unit>()
            val request = Request.Builder().url(server.url("/events")).build()
            val job = launch {
                client.sseFlow(request).collect { event ->
                    if (event == SseEvent.Open) opened.complete(Unit)
                }
            }

            withTimeout(5_000) { opened.await() }
            job.cancelAndJoin()

            // awaitClose must cancel EventSource; OkHttp should release its active call.
            withTimeout(5_000) {
                while (client.dispatcher.runningCallsCount() != 0) delay(10)
            }
            assertEquals(0, client.dispatcher.runningCallsCount())
        } finally {
            client.dispatcher.cancelAll()
            client.connectionPool.evictAll()
            server.shutdown()
        }
    }
}
