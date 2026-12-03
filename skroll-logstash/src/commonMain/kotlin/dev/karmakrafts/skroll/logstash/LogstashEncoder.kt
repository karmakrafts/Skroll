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

/**
 * Producer-side snapshot of a message awaiting asynchronous encoding.
 *
 * @property timestamp Wall-clock instant when the appender captured the message.
 * @property logger Originating logger reference, not a copy of its mutable state.
 * @property loggerName Logger context name captured at append time, or null when absent.
 * @property level Message severity.
 * @property message Already formatted message passed to the appender.
 * @property markerName Marker name captured at append time, or null for an unmarked message.
 */
@ExperimentalLoggingApi
data class LogstashEvent(
    val timestamp: Instant,
    val logger: Logger,
    val loggerName: String?,
    val level: Level,
    val message: String,
    val markerName: String?
)

/** Defines event bytes and connection framing, called by the appender's writer coroutine. */
@ExperimentalLoggingApi
fun interface LogstashEncoder {
    /** Encodes [event], including any separators needed to distinguish it from subsequent events. */
    fun encode(event: LogstashEvent): ByteArray
    /** Bytes written after each connection opens and before events; empty by default. */
    fun header(): ByteArray = byteArrayOf()
    /** Bytes written before graceful connection shutdown; empty by default and not sent on failed connections. */
    fun footer(): ByteArray = byteArrayOf()
}

/**
 * Encodes UTF-8 JSON objects containing timestamp, version, message, severity, optional logger name, and marker tags.
 *
 * Trace has numeric level 5000; other levels use their ordinal multiplied by 10000. Custom fields replace
 * standard fields, then additional fields replace either. Renaming and omission happen after those merges.
 *
 * @param customFields Constant JSON fields copied at construction.
 * @param fieldNames Copied mapping from original field names to output names; `[ignore]` omits a field.
 * If multiple fields map to one name, the last mapped value wins.
 * @param lineSeparator Text appended to each JSON object, normally a newline.
 * @param additionalFields Provider evaluated for each event on the writer coroutine.
 */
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