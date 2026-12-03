/*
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

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.sanitization.SanitizationMode
import dev.karmakrafts.skroll.config.extension.ConfigExtension
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Ref
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Covers the public loader and lazy runtime conversion without requiring a backend extension. */
class SerializableConfigTest {
    private fun load(json: String): SerializableConfig = SerializableConfig.load(Buffer().apply { writeString(json) })

    /** Keeps comments, trailing commas, and unknown keys compatible with the supported format. */
    @Test
    fun `Loader accepts relaxed JSON and preserves explicit disabled state`() {
        val config = load(
            """
            {
              // Human-edited configuration
              "enabled": false,
              "sanitization_mode": "HIDE",
              "future_option": {"nested": true},
            }
            """.trimIndent()
        )
        assertEquals(SerializableConfig.VERSION, config.version)
        assertFalse(config.enabled.resolve())
        assertFalse(config.asConfig().initialEnableState)
        assertEquals(SanitizationMode.HIDE, config.asConfig().sanitizationMode)
    }

    /** Refuses both older and newer explicitly requested configuration formats. */
    @Test
    fun `Loader rejects unsupported versions`() {
        for (version in listOf(SerializableConfig.VERSION - 1, SerializableConfig.VERSION + 1)) {
            val failure = assertFailsWith<IllegalStateException> { load("""{"version": $version}""") }
            assertEquals(
                "Incompatible Skroll config version $version, expected ${SerializableConfig.VERSION}",
                failure.message
            )
        }
    }

    /** Distinguishes live reference resolution from the runtime snapshot shared with the builder DSL. */
    @Test
    fun `Runtime conversion caches providers and applyConfig reuses the snapshot`() {
        var enabled = false
        var calls = 0
        SerializableConfig uses ConfigExtension {
            registerProvider("config-test.cached-level") { Level.TRACE }
            registerProvider("config-test.cached-enabled") {
                calls++
                enabled
            }
        }
        val serializable = SerializableConfig(
            level = Ref("config-test.cached-level"), enabled = Ref("config-test.cached-enabled")
        )
        assertEquals(0, calls)
        val runtime = serializable.asConfig()
        assertFalse(runtime.initialEnableState)
        assertEquals(Level.TRACE, runtime.initialLevel)
        assertEquals(1, calls)

        enabled = true
        assertSame(runtime, serializable.asConfig())
        val copied = Config { serializable.applyConfig() }
        assertEquals(runtime.initialLevel, copied.initialLevel)
        assertFalse(copied.initialEnableState)
        assertEquals(runtime.sanitizationMode, copied.sanitizationMode)
        assertEquals(1, calls)
        assertTrue(serializable.enabled.resolve())
        assertEquals(2, calls)
    }
}