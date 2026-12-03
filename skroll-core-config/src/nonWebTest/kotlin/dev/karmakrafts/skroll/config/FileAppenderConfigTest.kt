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
import dev.karmakrafts.skroll.api.backend.Backend.Companion
import dev.karmakrafts.skroll.appender.FileAppender
import dev.karmakrafts.skroll.backend.DefaultBackend
import kotlinx.io.Buffer
import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.writeString
import kotlinx.serialization.json.JsonPrimitive
import kotlin.random.Random
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Clock.System

/** Checks JSON-to-runtime file appender conversion on non-web targets that expose a file sink. */
class FileAppenderConfigTest {
    /** Selects the default backend and installs core configuration registrations before each test. */
    @BeforeTest
    fun setup() {
        Backend.set(DefaultBackend)
        SerializableConfig uses CoreConfigExtension
    }

    /** Verifies pattern, path, and formatter when conversion yields a runtime file appender. */
    @Test
    fun fileAppenderIsParsedCorrectly() {
        val path = Path(
            SystemTemporaryDirectory,
            "test_file_appender_config_${System.now().toEpochMilliseconds()}_${Random.nextLong()}.log"
        )
        val source = Buffer()
        source.writeString(
            """
            {
              "appenders": [
                {
                  "type": "file",
                  "path": ${JsonPrimitive(path.toString())}, // May be absolute or relative to the executable path
                  "pattern": "{{message}}",
                  "formatter": "default",
                  "platforms": ["LINUX", "WINDOWS", "MACOS", "UNKNOWN_JVM"],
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
        // If this is null, appender is not applicable to this platform
        val appender = config.appenders.firstOrNull() ?: return
        if (appender !is FileAppender) return
        assertEquals("{{message}}", appender.pattern)
        assertEquals(path, appender.path)
        assertSame(Backend.defaultFormatter, appender.formatter)
    }
}