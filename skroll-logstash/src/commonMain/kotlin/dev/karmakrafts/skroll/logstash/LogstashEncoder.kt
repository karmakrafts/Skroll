/*
 * Copyright 2025 - 2026 Karma Krafts
 * Copyright 2026 connect2x GmbH
 * Copyright 2026 Karma Krafts
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.karmakrafts.skroll.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Instant

/** Event data is captured on the producer, before asynchronous encoding. */
@ExperimentalLoggingApi
data class LogstashEvent(
    val timestamp: Instant,
    val logger: Logger,
    val loggerName: String?,
    val level: Level,
    val message: String,
    val markerName: String?
)

/** Encoders own framing, charset, and optional per-connection headers and footers. */
@ExperimentalLoggingApi
fun interface LogstashEncoder {
    fun encode(event: LogstashEvent): ByteArray
    fun header(): ByteArray = byteArrayOf()
    fun footer(): ByteArray = byteArrayOf()
}

/** UTF-8 JSON Lines, with configurable fields and additional per-event JSON providers. */
@ExperimentalLoggingApi
class LogstashJsonEncoder(
    customFields: Map<String, JsonElement> = emptyMap(),
    fieldNames: Map<String, String> = emptyMap(),
    private val lineSeparator: String = "\n",
    private val additionalFields: (LogstashEvent) -> Map<String, JsonElement> = { emptyMap() }
) : LogstashEncoder {
    private val customFields = customFields.toMap()
    private val fieldNames = fieldNames.toMap()

    override fun encode(event: LogstashEvent): ByteArray {
        val fields = buildJsonObject {
            put("@timestamp", event.timestamp.toString())
            put("@version", "1")
            put("message", event.message)
            event.loggerName?.let { put("logger_name", it) }
            put("level", event.level.name)
            put("level_value", if (event.level == Level.TRACE) 5000 else event.level.ordinal * 10000)
            event.markerName?.let { name -> put("tags", buildJsonArray { add(name) }) }
            customFields.forEach { (name, value) -> put(name, value) }
            additionalFields(event).forEach { (name, value) -> put(name, value) }
        }
        val renamed = fields.mapNotNull { (name, value) ->
            val fieldName = fieldNames[name] ?: name
            if (fieldName == "[ignore]") null else fieldName to value
        }.toMap()
        return (JsonObject(renamed).toString() + lineSeparator).encodeToByteArray()
    }
}