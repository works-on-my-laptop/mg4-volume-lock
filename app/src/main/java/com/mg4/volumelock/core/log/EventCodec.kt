package com.mg4.volumelock.core.log

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/** JSONL 编解码：用 kotlinx.serialization 的 JSON tree 构造，不手写转义。 */
object EventCodec {

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(event: LogEvent): String = buildJsonObject {
        put("ts", JsonPrimitive(event.ts))
        put("kind", JsonPrimitive(event.kind))
        put("msg", JsonPrimitive(event.message))
        event.detail?.let { put("detail", JsonPrimitive(it)) }
        if (event.error) put("error", JsonPrimitive(true))
    }.toString() + "\n"

    fun decode(line: String): LogEvent? = runCatching {
        val obj = json.parseToJsonElement(line).jsonObject
        LogEvent(
            ts = obj["ts"]?.jsonPrimitive?.long ?: return null,
            kind = obj["kind"]?.jsonPrimitive?.contentOrNull ?: return null,
            message = obj["msg"]?.jsonPrimitive?.contentOrNull ?: "",
            detail = obj["detail"]?.jsonPrimitive?.contentOrNull,
            error = obj["error"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
    }.getOrNull()
}
