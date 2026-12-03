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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Checks JSON event metadata, UTF-8 escaping, severity numbers, and configurable field/framing behavior. */
@OptIn(ExperimentalLoggingApi::class)
class LogstashEncoderTest {
    private val event = LogstashEvent(
        Instant.parse("2026-10-09T12:00:00Z"),
        TestLogger(),
        "test.logger",
        Level.INFO,
        "Quotes \" slash \\ newline\n Unicode ä 🌍",
        "security"
    )

    /** Checks a functional encoder forwards event bytes without adding connection framing. */
    @Test
    fun functionalEncoderUsesEmptyConnectionFramingByDefault() {
        val encoder = LogstashEncoder { it.message.encodeToByteArray() }
        assertContentEquals(event.message.encodeToByteArray(), encoder.encode(event))
        assertContentEquals(byteArrayOf(), encoder.header())
        assertContentEquals(byteArrayOf(), encoder.footer())
    }

    /** Verifies one-line framing preserves escaped message content and the standard metadata fields. */
    @Test
    fun jsonLinesPreserveMessageAndMetadata() {
        val encoded = LogstashJsonEncoder().encode(event).decodeToString()
        assertTrue(encoded.endsWith('\n'))
        assertEquals(1, encoded.count { it == '\n' })
        val json = Json.parseToJsonElement(encoded).jsonObject
        assertEquals(event.message, json.getValue("message").jsonPrimitive.content)
        assertEquals(event.timestamp.toString(), json.getValue("@timestamp").jsonPrimitive.content)
        assertEquals("1", json.getValue("@version").jsonPrimitive.content)
        assertEquals("test.logger", json.getValue("logger_name").jsonPrimitive.content)
        assertEquals("INFO", json.getValue("level").jsonPrimitive.content)
        assertEquals(20000, json.getValue("level_value").jsonPrimitive.int)
        assertEquals("security", json.getValue("tags").jsonArray.single().jsonPrimitive.content)
    }

    /** Checks the numeric level mapping for every Skroll severity, including fatal. */
    @Test
    fun allLevelsHaveLogbackCompatibleNumbers() {
        listOf(5000, 10000, 20000, 30000, 40000, 50000).forEachIndexed { index, number ->
            val encoded = LogstashJsonEncoder().encode(event.copy(level = Level.entries[index]))
            assertEquals(
                number,
                Json.parseToJsonElement(encoded.decodeToString()).jsonObject.getValue("level_value").jsonPrimitive.int
            )
        }
    }

    /** Checks constant/provider fields, renamed and suppressed fields, absent optional metadata, and CRLF framing. */
    @Test
    fun customFieldsProvidersRenamingAndSuppressionAreSupported() {
        val encoder = LogstashJsonEncoder(
            customFields = mapOf("service" to JsonPrimitive("test")),
            fieldNames = mapOf("message" to "log", "@version" to "[ignore]"),
            lineSeparator = "\r\n",
            additionalFields = { mapOf("answer" to JsonPrimitive(42)) })
        val encoded = encoder.encode(event.copy(loggerName = null, markerName = null)).decodeToString()
        assertTrue(encoded.endsWith("\r\n"))
        val json = Json.parseToJsonElement(encoded).jsonObject
        assertEquals(event.message, json.getValue("log").jsonPrimitive.content)
        assertEquals("test", json.getValue("service").jsonPrimitive.content)
        assertEquals(42, json.getValue("answer").jsonPrimitive.int)
        listOf("message", "@version", "logger_name", "tags").forEach { assertFalse(it in json) }
    }

    /** Checks provider overrides are merged before renaming and suppression, and evaluated for each event. */
    @Test
    fun additionalFieldsOverrideCustomAndStandardFieldsForEachEvent() {
        val encoder = LogstashJsonEncoder(
            customFields = mapOf("message" to JsonPrimitive("constant"), "service" to JsonPrimitive("test")),
            fieldNames = mapOf("message" to "log", "service" to "[ignore]"),
            additionalFields = {
                mapOf("message" to JsonPrimitive("provided: ${it.message}"), "service" to JsonPrimitive("hidden"))
            }
        )
        listOf("first", "second").forEach { message ->
            val json = Json.parseToJsonElement(encoder.encode(event.copy(message = message)).decodeToString()).jsonObject
            assertEquals("provided: $message", json.getValue("log").jsonPrimitive.content)
            assertFalse("message" in json)
            assertFalse("service" in json)
        }
    }

    /** Verifies caller mutations cannot change the encoder's constant fields or output-name mapping. */
    @Test
    fun constructorSnapshotsMutableFieldMaps() {
        val customFields = mutableMapOf("service" to JsonPrimitive("original"))
        val fieldNames = mutableMapOf("message" to "log")
        val encoder = LogstashJsonEncoder(customFields, fieldNames)
        customFields["service"] = JsonPrimitive("changed")
        customFields["extra"] = JsonPrimitive(true)
        fieldNames["message"] = "[ignore]"
        fieldNames["level"] = "severity"

        val json = Json.parseToJsonElement(encoder.encode(event).decodeToString()).jsonObject
        assertEquals("original", json.getValue("service").jsonPrimitive.content)
        assertEquals(event.message, json.getValue("log").jsonPrimitive.content)
        assertEquals("INFO", json.getValue("level").jsonPrimitive.content)
        listOf("message", "extra", "severity").forEach { assertFalse(it in json) }
    }

    /** Checks colliding output names retain the last field value rather than emitting duplicate JSON keys. */
    @Test
    fun lastFieldWinsWhenRenamedFieldsCollide() {
        val encoder = LogstashJsonEncoder(
            customFields = linkedMapOf("first" to JsonPrimitive(1), "second" to JsonPrimitive(2)),
            fieldNames = mapOf("first" to "shared", "second" to "shared"),
            lineSeparator = ""
        )
        val encoded = encoder.encode(event).decodeToString()
        val json = Json.parseToJsonElement(encoded).jsonObject
        assertEquals(2, json.getValue("shared").jsonPrimitive.int)
        assertFalse("first" in json)
        assertFalse("second" in json)
        assertTrue(encoded.endsWith('}'))
        assertEquals(1, Regex("\"shared\":").findAll(encoded).count())
    }
}