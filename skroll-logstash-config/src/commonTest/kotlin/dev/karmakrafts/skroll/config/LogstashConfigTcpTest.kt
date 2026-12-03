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

@file:OptIn(ExperimentalLoggingApi::class)

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.backend.DefaultBackend
import dev.karmakrafts.skroll.logstash.LogstashAppender
import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.InetSocketAddress
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.openReadChannel
import io.ktor.utils.io.readLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** Exercises the registered serializable appender factory through runtime creation and loopback TCP delivery. */
@OptIn(ExperimentalLoggingApi::class)
class LogstashConfigTcpTest {
    /** Installs the default backend and registers the core and Logstash configuration extensions. */
    @BeforeTest
    fun setup() {
        Backend.set(DefaultBackend)
        SerializableConfig uses CoreConfigExtension
        SerializableConfig uses LogstashConfigExtension
    }

    /** Checks runtime caching, resolved options, filtering, JSON field customization, startup, and shutdown EOF. */
    @Test
    fun registeredFactoryDeliversFilteredJsonLinesAndClosesTheConnection() = runTest {
        assertFactoryDelivery()
    }

    private suspend fun assertFactoryDelivery() = withContext(Dispatchers.IO) {
        val selector = SelectorManager(Dispatchers.IO)
        val server = aSocket(selector).tcp().bind("127.0.0.1", 0)
        var appender: LogstashAppender? = null
        try {
            withTimeout(10.seconds) {
                val source = Buffer()
                source.writeString(
                    """
                    {
                      "conditions": [{"type": "message", "name": "accepted", "condition": "NOT_CONTAINS", "value": "excluded"}],
                      "appenders": [{
                        "type": "logstash",
                        "destinations": ["127.0.0.1:${(server.localAddress as InetSocketAddress).port}"],
                        "name": "remote",
                        "pattern": "{{level}} {{message}}",
                        "formatter": "default",
                        "filter": {"conditions": ["{conditions:accepted}"]},
                        "shutdown_grace_period": "PT2S",
                        "flush_timeout": "PT3S",
                        "encoder": {"custom_fields": {"service": "config-test"}, "field_names": {"message": "text"}}
                      }]
                    }
                    """.trimIndent()
                )
                val serializable = SerializableConfig.load(source)
                val runtime = serializable.asConfig()
                val remote = assertIs<LogstashAppender>(runtime.appenders.single())
                appender = remote
                assertSame(runtime, serializable.asConfig())
                assertEquals("remote", remote.name)
                assertEquals("{{level}} {{message}}", remote.pattern)
                assertSame(Backend.defaultFormatter, remote.formatter)
                assertTrue(remote.isStarted)
                val received = async(Dispatchers.IO) {
                    val client = server.accept()
                    try {
                        val input = client.openReadChannel()
                        val line = input.readLine()!!
                        assertNull(input.readLine())
                        Json.parseToJsonElement(line).jsonObject
                    }
                    finally {
                        client.close()
                    }
                }
                val logger = Logger("config.test")
                remote.append(logger, Level.INFO, "excluded", null)
                remote.append(logger, Level.INFO, "ä 🌍", null)
                remote.flushSuspend()
                remote.stopSuspend()
                assertFalse(remote.isStarted)
                val event = received.await()
                assertEquals("ä 🌍", event.getValue("text").jsonPrimitive.content)
                assertEquals("config.test", event.getValue("logger_name").jsonPrimitive.content)
                assertEquals("config-test", event.getValue("service").jsonPrimitive.content)
                assertEquals("INFO", event.getValue("level").jsonPrimitive.content)
            }
        }
        finally {
            appender?.stopSuspend()
            server.close()
            selector.close()
        }
    }
}