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

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.backend.DefaultBackend
import dev.karmakrafts.skroll.config.appender.LogstashAppender
import dev.karmakrafts.skroll.config.extension.ConfigExtension
import dev.karmakrafts.skroll.config.logstash.LogstashConnectionStrategy
import dev.karmakrafts.skroll.config.serialization.RefOrValue.TemplateRef
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import dev.karmakrafts.skroll.logstash.LogstashConfig
import dev.karmakrafts.skroll.logstash.LogstashDestination
import dev.karmakrafts.skroll.logstash.LogstashEvent
import dev.karmakrafts.skroll.logstash.PreferPrimaryStrategy
import dev.karmakrafts.skroll.logstash.RandomDestinationStrategy
import dev.karmakrafts.skroll.logstash.RoundRobinStrategy
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Checks serializable Logstash defaults, reference resolution, encoder options, validation, and round trips. */
@OptIn(ExperimentalLoggingApi::class)
class LogstashConfigTest {
    /** Installs the default backend and registers the core and Logstash configuration extensions. */
    @BeforeTest
    fun setup() {
        Backend.set(DefaultBackend)
        SerializableConfig uses CoreConfigExtension
        SerializableConfig uses LogstashConfigExtension
    }

    private fun load(options: String): LogstashAppender {
        val source = Buffer()
        source.writeString("""{"appenders": [{"type": "logstash", $options}]}""")
        return assertIs<LogstashAppender>(SerializableConfig.load(source).appenders.single())
    }

    /** Compares resolved transport, strategy, formatting, naming, and filter defaults with runtime defaults. */
    @Test
    fun defaultsMatchTheRuntimeConfiguration() {
        val appender = load(""""destinations": ["localhost"]""")
        val actual = appender.asLogstashConfig()
        val expected = LogstashConfig(listOf(LogstashDestination("localhost")))
        assertEquals(expected.destinations, actual.destinations)
        assertEquals(expected.ringBufferSize, actual.ringBufferSize)
        assertEquals(expected.appendTimeout, actual.appendTimeout)
        assertEquals(expected.reconnectionDelay, actual.reconnectionDelay)
        assertEquals(expected.connectionTimeout, actual.connectionTimeout)
        assertEquals(expected.writeTimeout, actual.writeTimeout)
        assertEquals(expected.writeBufferSize, actual.writeBufferSize)
        assertEquals(expected.keepAliveDuration, actual.keepAliveDuration)
        assertEquals(expected.keepAliveMessage, actual.keepAliveMessage)
        assertContentEquals(expected.keepAliveBytes, actual.keepAliveBytes)
        assertEquals(expected.shutdownGracePeriod, actual.shutdownGracePeriod)
        assertEquals(expected.flushTimeout, actual.flushTimeout)
        assertNull(actual.tls)
        val strategy = assertIs<PreferPrimaryStrategy>(actual.connectionStrategy)
        assertEquals(10.seconds, strategy.minConnectionTimeBeforePrimary)
        assertNull(strategy.secondaryConnectionTTL)
        assertEquals("{{message}}", appender.pattern.resolve())
        assertEquals("default", appender.formatter.resolve())
        assertNull(appender.name.resolve())
        assertTrue(appender.filter.resolve()(Logger("test"), Level.INFO, "message", null))
    }

    /** Verifies endpoint parsing and preservation of zero/negative durations, raw heartbeat bytes, and nulls. */
    @Test
    fun transportOptionsAreResolvedWithoutLosingZeroNegativeOrNullableValues() {
        val config = load(
            """
            "destinations": ["primary:5000", " [::1]:5001 "],
            "ring_buffer_size": 16,
            "append_timeout": "-PT0.001S",
            "reconnection_delay": "PT0.1S",
            "connection_timeout": "PT0S",
            "write_timeout": "PT2S",
            "write_buffer_size": 0,
            "keep_alive_duration": "PT3S",
            "keep_alive_message": "ping\r\n",
            "keep_alive_bytes": [0, 10, -1],
            "shutdown_grace_period": "PT0S",
            "flush_timeout": "PT4S"
            """.trimIndent()
        ).asLogstashConfig()
        assertEquals(
            listOf(LogstashDestination("primary", 5000), LogstashDestination("::1", 5001)), config.destinations
        )
        assertEquals(16, config.ringBufferSize)
        assertEquals((-1).milliseconds, config.appendTimeout)
        assertEquals(100.milliseconds, config.reconnectionDelay)
        assertEquals(Duration.ZERO, config.connectionTimeout)
        assertEquals(2.seconds, config.writeTimeout)
        assertEquals(0, config.writeBufferSize)
        assertEquals(3.seconds, config.keepAliveDuration)
        assertEquals("ping\r\n", config.keepAliveMessage)
        assertContentEquals(byteArrayOf(0, 10, -1), config.keepAliveBytes)
        assertEquals(Duration.ZERO, config.shutdownGracePeriod)
        assertEquals(4.seconds, config.flushTimeout)
        val nullable = load(""""destinations": ["host"], "keep_alive_duration": null, "keep_alive_bytes": null""")
        assertNull(nullable.asLogstashConfig().keepAliveDuration)
        assertNull(nullable.asLogstashConfig().keepAliveBytes)
    }

    /** Checks that each serialized strategy creates the matching runtime policy with its configured lifetimes. */
    @Test
    fun allBuiltInStrategiesRetainTheirOptions() {
        fun strategy(value: String) =
            load(""""destinations": ["host"], "connection_strategy": $value""").asLogstashConfig().connectionStrategy

        val primary = assertIs<PreferPrimaryStrategy>(
            strategy(
                """{"type": "prefer_primary", "min_connection_time_before_primary": "PT2S", "secondary_connection_ttl": "PT3S"}"""
            )
        )
        assertEquals(2.seconds, primary.minConnectionTimeBeforePrimary)
        assertNull(primary.connectionTTL(0))
        assertEquals(3.seconds, primary.connectionTTL(1))
        val roundRobin = assertIs<RoundRobinStrategy>(strategy("""{"type": "round_robin", "connection_ttl": "PT4S"}"""))
        assertEquals(4.seconds, roundRobin.connectionTTL)
        val random = assertIs<RandomDestinationStrategy>(strategy("""{"type": "random", "connection_ttl": "PT5S"}"""))
        assertEquals(5.seconds, random.connectionTTL)
        assertNull(strategy("""{"type": "round_robin"}""").connectionTTL(0))
        assertNull(strategy("""{"type": "random", "connection_ttl": null}""").connectionTTL(0))
    }

    /** Verifies providers and contextual templates resolve inside endpoints, transport limits, strategies, and JSON. */
    @Test
    fun providersAndContextualTemplatesResolveInNestedOptions() {
        SerializableConfig uses ConfigExtension {
            registerProvider("stash.host") { "localhost" }
            registerProvider("stash.port") { 6000 }
            registerProvider("stash.buffer") { 32 }
            registerProvider("stash.timeout") { 2.seconds }
            registerProvider("stash.service") { JsonPrimitive("test-service") }
            registerProvider("stash.destinations") { listOf(Value("localhost:6001")) }
            registerTemplateProvider("stash") { name ->
                assertEquals("ttl", name)
                assertEquals(Level.DEBUG, level.resolve())
                3.seconds
            }
        }
        val source = Buffer()
        source.writeString(
            """
            {
              "level": "DEBUG",
              "appenders": [{
                "type": "logstash",
                "destinations": ["{stash.host}:{stash.port}"],
                "ring_buffer_size": "{stash.buffer}",
                "connection_timeout": "{stash.timeout}",
                "connection_strategy": {"type": "round_robin", "connection_ttl": "{stash:ttl}"},
                "encoder": {"custom_fields": {"service": "{stash.service}"}}
              }]
            }
            """.trimIndent()
        )
        val appender = assertIs<LogstashAppender>(SerializableConfig.load(source).appenders.single())
        val config = appender.asLogstashConfig()
        assertEquals(listOf(LogstashDestination("localhost", 6000)), config.destinations)
        assertEquals(32, config.ringBufferSize)
        assertEquals(2.seconds, config.connectionTimeout)
        assertEquals(3.seconds, config.connectionStrategy.connectionTTL(0))
        assertEquals("test-service", encoded(appender).getValue("service").jsonPrimitive.content)
        assertEquals(
            listOf(LogstashDestination("localhost", 6001)),
            load(""""destinations": "{stash.destinations}"""").asLogstashConfig().destinations
        )
    }

    /** Whole transport containers and nested strategy durations use the appender's owning configuration. */
    @Test
    fun transportTemplatesResolveContainersAndEveryStrategyWithTheSameOwner() {
        val resolved = mutableListOf<String>()
        SerializableConfig uses ConfigExtension {
            registerTemplateProvider("stash-transport-test") { name ->
                assertEquals(Level.DEBUG, level.resolve())
                resolved += name
                when (name) {
                    "destinations" -> listOf(TemplateRef<String>("stash-transport-test", "endpoint"))
                    "endpoint" -> "localhost:6002"
                    "ttl" -> 4.seconds
                    "prefer_primary" -> LogstashConnectionStrategy.PreferPrimary(
                        minConnectionTimeBeforePrimary = TemplateRef("stash-transport-test", "ttl"),
                        secondaryConnectionTTL = TemplateRef("stash-transport-test", "ttl")
                    )
                    "round_robin" -> LogstashConnectionStrategy.RoundRobin(
                        TemplateRef("stash-transport-test", "ttl")
                    )
                    "random" -> LogstashConnectionStrategy.Random(TemplateRef("stash-transport-test", "ttl"))
                    else -> error("Unexpected template $name")
                }
            }
        }
        for (strategyName in listOf("prefer_primary", "round_robin", "random")) {
            resolved.clear()
            val source = Buffer().apply {
                writeString(
                    """
                    {
                      "level": "DEBUG",
                      "appenders": [{
                        "type": "logstash",
                        "destinations": "{stash-transport-test:destinations}",
                        "connection_strategy": "{stash-transport-test:$strategyName}"
                      }]
                    }
                    """.trimIndent()
                )
            }
            val appender = assertIs<LogstashAppender>(SerializableConfig.load(source).appenders.single())
            val config = appender.asLogstashConfig()
            assertEquals(listOf(LogstashDestination("localhost", 6002)), config.destinations)
            when (strategyName) {
                "prefer_primary" -> {
                    val strategy = assertIs<PreferPrimaryStrategy>(config.connectionStrategy)
                    assertEquals(4.seconds, strategy.minConnectionTimeBeforePrimary)
                    assertNull(strategy.connectionTTL(0))
                }
                "round_robin" -> assertIs<RoundRobinStrategy>(config.connectionStrategy)
                "random" -> assertIs<RandomDestinationStrategy>(config.connectionStrategy)
            }
            assertEquals(4.seconds, config.connectionStrategy.connectionTTL(1))
            assertEquals(setOf("destinations", "endpoint", strategyName, "ttl"), resolved.toSet())
        }
    }

    private fun encoded(appender: LogstashAppender) = Json.parseToJsonElement(
        appender.encoder.resolveTemplate(appender.config).asEncoder(appender.config).encode(
            LogstashEvent(Instant.fromEpochMilliseconds(0), Logger("test"), "test", Level.INFO, "ä 🌍", "tag")
        ).decodeToString().trimEnd()
    ).jsonObject

    /** Resolves template-backed map containers and their nested values against the same owning configuration. */
    @Test
    fun encoderTemplatesResolveNestedMapsValuesAndFramingWithConfigurationContext() {
        val resolved = mutableSetOf<String>()
        SerializableConfig uses ConfigExtension {
            registerTemplateProvider("stash-nested-test") { name ->
                assertEquals(Level.DEBUG, level.resolve())
                resolved += name
                when (name) {
                    "fields" -> mapOf(
                        "service" to TemplateRef<JsonElement>("stash-nested-test", "service"),
                        "count" to Value(JsonPrimitive(7))
                    )
                    "names" -> mapOf(
                        "message" to TemplateRef<String>("stash-nested-test", "text"),
                        "@version" to Value("[ignore]")
                    )
                    "service" -> JsonPrimitive("nested-service")
                    "text" -> "body"
                    "separator" -> "\r\n"
                    else -> error("Unexpected template $name")
                }
            }
        }
        val source = Buffer()
        source.writeString(
            """
            {
              "level": "DEBUG",
              "appenders": [{
                "type": "logstash",
                "destinations": ["localhost"],
                "encoder": {
                  "custom_fields": "{stash-nested-test:fields}",
                  "field_names": "{stash-nested-test:names}",
                  "line_separator": "{stash-nested-test:separator}"
                }
              }]
            }
            """.trimIndent()
        )
        val appender = assertIs<LogstashAppender>(SerializableConfig.load(source).appenders.single())
        val encoder = appender.encoder.resolveTemplate(appender.config).asEncoder(appender.config)
        val output = encoder.encode(
            LogstashEvent(Instant.fromEpochMilliseconds(0), Logger("test"), null, Level.INFO, "ä 🌍", null)
        ).decodeToString()
        assertTrue(output.endsWith("\r\n"))
        val fields = Json.parseToJsonElement(output.removeSuffix("\r\n")).jsonObject
        assertEquals(JsonPrimitive("nested-service"), fields["service"])
        assertEquals(JsonPrimitive(7), fields["count"])
        assertEquals(JsonPrimitive("ä 🌍"), fields["body"])
        assertFalse("message" in fields)
        assertFalse("@version" in fields)
        assertEquals(setOf("fields", "names", "service", "text", "separator"), resolved)
    }

    /** Missing references in nested custom fields must fail instead of silently becoming literal JSON. */
    @Test
    fun unknownEncoderFieldTemplatesFailDuringEncoderConversion() {
        val appender = load(
            """"destinations": ["localhost"],
                "encoder": {"custom_fields": {"service": "{stash-encoder-missing:service}"}}"""
        )
        val failure = assertFailsWith<IllegalStateException> { encoded(appender) }
        assertTrue(failure.message.orEmpty().contains("stash-encoder-missing:service"))
    }

    /** Checks structured custom values, field renaming and omission, Unicode text, and CRLF output framing. */
    @Test
    fun jsonEncoderPreservesStructuredFieldsRenamingOmissionAndFraming() {
        val appender = load(
            """
            "destinations": ["host"],
            "encoder": {
              "custom_fields": {"service": "test", "count": 3, "metadata": {"active": true}, "values": [1, null]},
              "field_names": {"message": "text", "@version": "[ignore]"},
              "line_separator": "\r\n"
            }
            """.trimIndent()
        )
        val fields = encoded(appender)
        assertEquals("ä 🌍", fields.getValue("text").jsonPrimitive.content)
        assertFalse("message" in fields)
        assertFalse("@version" in fields)
        assertEquals(JsonPrimitive(3), fields["count"])
        assertEquals(Json.parseToJsonElement("""{"active":true}"""), fields["metadata"])
        assertEquals(Json.parseToJsonElement("[1,null]"), fields["values"])
        val bytes = appender.encoder.resolve().asEncoder(appender.config).encode(
            LogstashEvent(Instant.fromEpochMilliseconds(0), Logger("test"), null, Level.INFO, "message", null)
        )
        assertTrue(bytes.decodeToString().endsWith("\r\n"))
    }

    /** Verifies serialization round trips preserve appender equality and nested runtime timing options. */
    @OptIn(InternalConfigApi::class)
    @Test
    fun serializableAppenderRoundTripsIncludingNestedStrategies() {
        val original = load(
            """"destinations": ["host:5000"], "append_timeout": "PT0.25S",
                "connection_strategy": {"type": "round_robin", "connection_ttl": "PT10S"},
                "encoder": {"custom_fields": {"service": "test"}}"""
        )
        val json = Json {
            encodeDefaults = true
            serializersModule = SerializableConfig.serializersModule
        }
        val restored = json.decodeFromString<LogstashAppender>(json.encodeToString(original))
        SerializableConfig(appenders = listOf(restored))
        assertEquals(original, restored)
        assertEquals(250.milliseconds, restored.asLogstashConfig().appendTimeout)
        assertEquals(10.seconds, restored.asLogstashConfig().connectionStrategy.connectionTTL(0))
    }

    /** Checks malformed endpoints and invalid transport or strategy limits fail during runtime conversion. */
    @Test
    fun invalidDestinationsAndTransportSettingsFailBeforeStartingAnAppender() {
        val options = listOf(
            "\"destinations\": []",
            "\"destinations\": [\"\"]",
            "\"destinations\": [\"host:65536\"]",
            "\"destinations\": [\"::1\"]",
            "\"ring_buffer_size\": 0",
            "\"ring_buffer_size\": 3",
            "\"write_buffer_size\": -1",
            "\"reconnection_delay\": \"PT0S\"",
            "\"connection_timeout\": \"-PT1S\"",
            "\"write_timeout\": \"-PT1S\"",
            "\"keep_alive_duration\": \"PT0S\"",
            "\"shutdown_grace_period\": \"-PT1S\"",
            "\"flush_timeout\": \"PT0S\"",
            "\"connection_strategy\": {\"type\": \"prefer_primary\", \"min_connection_time_before_primary\": \"-PT1S\"}",
            "\"connection_strategy\": {\"type\": \"prefer_primary\", \"secondary_connection_ttl\": \"PT0S\"}",
            "\"connection_strategy\": {\"type\": \"round_robin\", \"connection_ttl\": \"PT0S\"}",
            "\"connection_strategy\": {\"type\": \"random\", \"connection_ttl\": \"-PT1S\"}"
        )
        for (option in options) {
            val properties =
                if (option.startsWith("\"destinations\"")) option else "\"destinations\": [\"host\"], $option"
            assertFailsWith<IllegalArgumentException>(option) { load(properties).config.asConfig() }
        }
    }

    /** Checks missing destinations, unknown strategy types, invalid durations, and unresolved provider references. */
    @Test
    fun missingDestinationsUnknownStrategiesAndMalformedDurationsAreRejected() {
        assertFailsWith<SerializationException> { load(""""name": "missing"""") }
        assertFailsWith<SerializationException> {
            load(""""destinations": ["host"], "connection_strategy": {"type": "unknown"}""")
        }
        assertFailsWith<IllegalArgumentException> {
            load(""""destinations": ["host"], "connection_timeout": "not-a-duration"""")
        }
        assertFailsWith<IllegalStateException> {
            load(""""destinations": ["{missing.logstash.host}"]""").asLogstashConfig()
        }
    }

    /** Checks that serialized TLS enablement preserves the runtime platform's support or rejection behavior. */
    @Test
    fun tlsPreservesRuntimePlatformValidation() {
        val supported = try {
            LogstashConfig(listOf(LogstashDestination("host")), tls = {})
            true
        } catch (_: IllegalArgumentException) {
            false
        }
        val appender = load(""""destinations": ["host"], "tls": true""")
        if (supported) assertTrue(appender.asLogstashConfig().tls != null)
        else assertFailsWith<IllegalArgumentException> { appender.asLogstashConfig() }
    }
}