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
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.backend.DefaultBackend
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Integration coverage for JSON defaults and conversion through the core configuration extension. */
class CoreConfigTest {
    /** Selects the default backend and registers the core serializable types before each test. */
    @BeforeTest
    fun setup() {
        Backend.set(DefaultBackend)
        SerializableConfig uses CoreConfigExtension
    }

    /** Checks that an empty JSON object produces the default level, enabled logging, and no appenders. */
    @Test
    fun `Empty file creates default config`() {
        val emptySource = Buffer()
        emptySource.writeString("{}")
        (val initialLevel, val initialEnableState, val appenders) = SerializableConfig.load(emptySource).asConfig()
        assertEquals(Level.default, initialLevel)
        assertTrue(initialEnableState)
        assertTrue(appenders.isEmpty())
    }

    /** Checks that a JSON TRACE setting becomes the runtime initial level. */
    @Test
    fun `Initial level is set correctly`() {
        val source = Buffer()
        source.writeString(
            """
            {
              "level": "TRACE" // Enable tracing for all created logger by default
            }
        """.trimIndent()
        )
        val config = SerializableConfig.load(source).asConfig()
        assertEquals(Level.TRACE, config.initialLevel)
    }

    /** Checks that explicit JSON enablement reaches the runtime configuration. */
    @Test
    fun `Initial enable state is set correctly`() {
        val source = Buffer()
        source.writeString(
            """
            {
              "enabled": true // Enable all created logger by default
            }
        """.trimIndent()
        )
        val config = SerializableConfig.load(source).asConfig()
        assertTrue(config.initialEnableState)
    }

    /** Verifies console-description conversion preserves the pattern and selects the default formatter. */
    @Test
    fun `Console appender is parsed correctly`() {
        val source = Buffer()
        source.writeString(
            """
            {
              "appenders": [
                {
                  "type": "console",
                  "pattern": "{{message}}",
                  "formatter": "default",
                  "filter": {
                    "conditions": [
                      {
                        "type": "message",
                        "condition": "NOT_CONTAINS",
                        "value": "YOPYOPYOP"
                      }
                    ]
                  }
                }
              ]   
            }
        """.trimIndent()
        )
        val config = SerializableConfig.load(source).asConfig()
        val appender = config.appenders.first()
        assertEquals("{{message}}", appender.pattern)
        assertSame(Backend.defaultFormatter, appender.formatter)
    }
}