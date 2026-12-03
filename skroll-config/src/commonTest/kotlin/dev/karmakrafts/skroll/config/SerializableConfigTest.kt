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
import dev.karmakrafts.skroll.config.condition.AlwaysCondition
import dev.karmakrafts.skroll.config.condition.AndCondition
import dev.karmakrafts.skroll.config.extension.ConfigExtension
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Ref
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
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

    /** Merging resolves flags and levels while retaining left-hand condition and presentation settings. */
    @Test
    fun mergingConfigsCombinesLevelsAndEnablementAndRetainsLeftSettings() {
        val conditions = listOf(AndCondition(emptyList(), Value("left")))
        val colors = mapOf(Level.INFO to Value("\u001B[32m"))
        for (leftLevel in listOf(Level.TRACE, Level.ERROR)) {
            for (rightLevel in listOf(Level.DEBUG, Level.FATAL)) {
                for (leftEnabled in listOf(false, true)) {
                    for (rightEnabled in listOf(false, true)) {
                        val left = SerializableConfig(
                            version = 2,
                            level = Value(leftLevel),
                            enabled = Value(leftEnabled),
                            conditions = conditions,
                            sanitizationMode = Value(SanitizationMode.HIDE),
                            levelColors = colors
                        )
                        val right = SerializableConfig(
                            version = 3,
                            level = Value(rightLevel),
                            enabled = Value(rightEnabled),
                            conditions = listOf(AlwaysCondition)
                        )
                        val merged = left + right
                        assertEquals(3, merged.version)
                        assertEquals(Value(maxOf(leftLevel, rightLevel)), merged.level)
                        assertEquals(Value(leftEnabled && rightEnabled), merged.enabled)
                        assertEquals(conditions, merged.conditions)
                        assertEquals(Value(SanitizationMode.HIDE), merged.sanitizationMode)
                        assertEquals(colors, merged.levelColors)
                        assertEquals(Value(leftEnabled), left.enabled)
                        assertEquals(Value(rightEnabled), right.enabled)
                    }
                }
            }
        }
    }

    /** Level combination uses the current provider value independently of runtime conversion caching. */
    @Test
    fun combinedLevelResolvesProvidersOnEachCallAndRespectsDefaultLevel() {
        var level = Level.TRACE
        SerializableConfig uses ConfigExtension {
            registerProvider("config-test.combined-level") { level }
        }
        val config = SerializableConfig(level = Ref("config-test.combined-level"))
        for (candidate in Level.entries) {
            level = candidate
            assertEquals(minOf(candidate, Level.default), config.getCombinedLevel())
        }
    }

    /** Keeps comments, trailing commas, and unknown keys compatible with the supported format. */
    @Test
    fun loaderAcceptsRelaxedJsonAndPreservesExplicitDisabledState() {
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
    fun loaderRejectsUnsupportedVersions() {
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
    fun runtimeConversionCachesProvidersAndApplyConfigReusesTheSnapshot() {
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