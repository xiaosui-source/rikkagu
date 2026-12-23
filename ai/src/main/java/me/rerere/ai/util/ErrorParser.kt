\uFEFF/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.ai.util

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Response
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val MAX_RAW_ERROR_LENGTH = 500

/**
 * HTTP 接口错误。状态码、Retry-After 和 limitSource 仅对请求被 HTTP 层拒绝时有效。
 * 保留单参数构造兼容现有调用点。
 */
class HttpException(
    message: String,
    val statusCode: Int? = null,
    val retryAfter: Duration? = null,
    val limitSource: String? = null,
) : RuntimeException(message)

/** 将非 2xx 响应转换成结构化异常，保留限流元数据以便上层作出精确重试判断。 */
internal fun Response.toHttpException(body: String?, message: String? = null): HttpException {
    val element = body?.takeIf { it.isNotBlank() }
        ?.let { runCatching { Json.parseToJsonElement(it) }.getOrNull() }
        ?.takeIf { it is JsonObject || it is JsonArray }
    val metadata = ((element as? JsonObject)?.get("error") as? JsonObject)
        ?.get("metadata") as? JsonObject
    val rawMessage = body.orEmpty().trim().take(MAX_RAW_ERROR_LENGTH)
    return HttpException(
        message = message
            ?: element?.parseErrorDetail()?.message
            ?: listOf("HTTP $code", rawMessage).filter { it.isNotEmpty() }.joinToString(": "),
        statusCode = code,
        retryAfter = retryAfterDuration(),
        limitSource = (metadata?.get("limit_source") as? JsonPrimitive)?.contentOrNull,
    )
}

/**
 * SSE 失败处理：HTTP 非成功响应必须转成异常；成功状态但返回 JSON 错误体时尽量解析详情。
 * [body] 可传入调用方已读取的响应体，避免重复消费 ResponseBody。
 */
internal fun sseFailure(error: Throwable?, response: Response?, body: String? = null): Throwable {
    val rawBody = body ?: runCatching { response?.body?.string() }.getOrNull()
    if (response != null && !response.isSuccessful) {
        return response.toHttpException(rawBody)
    }
    val detail = rawBody?.takeIf { it.isNotBlank() }
        ?.let { runCatching { Json.parseToJsonElement(it).parseErrorDetail() }.getOrNull() }
    return detail ?: error ?: HttpException("Stream failed")
}

private fun Response.retryAfterDuration(): Duration? {
    val value = header("Retry-After")?.trim() ?: return null
    val wait = value.toLongOrNull()?.seconds
        ?: headers.getDate("Retry-After")
            ?.let { (it.time - Clock.System.now().toEpochMilliseconds()).milliseconds }
    return wait?.takeIf { it.isPositive() }
}

fun JsonElement.parseErrorDetail(): HttpException {
    return when (this) {
        is JsonObject -> {
            // 尝试获取常见的错误字段
            val errorFields = listOf("error", "detail", "message", "description")
            val foundField = errorFields.firstOrNull { this[it] != null }
            if (foundField != null) {
                this[foundField]!!.parseErrorDetail()
            } else {
                HttpException(Json.encodeToString(JsonElement.serializer(), this))
            }
        }
        is JsonArray -> {
            if (isEmpty()) HttpException("Unknown error: Empty JSON array")
            else first().parseErrorDetail()
        }
        is JsonPrimitive -> HttpException(jsonPrimitive.content)
        else -> HttpException(Json.encodeToString(JsonElement.serializer(), this))
    }
}
