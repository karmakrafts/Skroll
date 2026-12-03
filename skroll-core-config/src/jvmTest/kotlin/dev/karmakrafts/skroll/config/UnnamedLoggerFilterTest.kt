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

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.backend.DefaultBackend
import kotlinx.io.Buffer
import kotlinx.io.writeString
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals

/** JVM output regression coverage for JSON logger-name exclusions and unnamed loggers. */
class UnnamedLoggerFilterTest {
    /** Captures both console appenders to verify only named loggers with excluded prefixes are filtered. */
    @Test
    fun `JSON name exclusions keep unnamed loggers and reject only matching prefixes`() {
        val previousConfig = DefaultBackend.configSpec
        val previousOut = System.out
        val bytes = ByteArrayOutputStream()
        val capture = PrintStream(bytes)
        try {
            Backend.set(DefaultBackend)
            SerializableConfig uses CoreConfigExtension
            val source = Buffer().apply {
                writeString(
                    """
                        {
                          "version": 1, "level": "DEBUG", "enabled": true,
                          "appenders": [
                            {
                              "type": "system_console", "name": "filtered",
                              "pattern": "filtered:{{message}}", "formatter": "default",
                              "filter": { "conditions": [
                                { "type": "and", "conditions": [
                                  { "type": "logger_name", "condition": "NOT_STARTS_WITH",
                                    "value": "de.connect2x.trixnity.client.store" },
                                  { "type": "logger_name", "condition": "NOT_STARTS_WITH",
                                    "value": "de.connect2x.trixnity.client.MatrixClient" }
                                ] }
                              ] }
                            },
                            {
                              "type": "system_console", "name": "unfiltered",
                              "pattern": "unfiltered:{{message}}", "formatter": "default"
                            }
                          ]
                        }
                        """.trimIndent()
                )
            }
            val config = SerializableConfig.load(source).asConfig()
            DefaultBackend.configSpec = { setFrom(config) }
            System.setOut(capture)
            Logger().debug { "unnamed" }
            Logger("de.connect2x.trixnity.client.store.Store").debug { "excluded-store" }
            Logger("de.connect2x.trixnity.client.MatrixClient").debug { "excluded-client" }
            Logger("my.application").debug { "allowed" }
            Logger("").debug { "empty-name" }
            capture.flush()
            val lines = bytes.toString(Charsets.UTF_8).lineSequence().filter { it.isNotEmpty() }.toList()
            assertEquals(
                listOf(
                    "filtered:unnamed",
                    "unfiltered:unnamed",
                    "unfiltered:excluded-store",
                    "unfiltered:excluded-client",
                    "filtered:allowed",
                    "unfiltered:allowed",
                    "filtered:empty-name",
                    "unfiltered:empty-name",
                ),
                lines,
            )
        }
        finally {
            System.setOut(previousOut)
            capture.close()
            DefaultBackend.configSpec = previousConfig
            Backend.reset()
        }
    }
}
