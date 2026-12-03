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
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.backend.DefaultBackend
import dev.karmakrafts.skroll.config.appender.ConsoleAppender
import dev.karmakrafts.skroll.config.condition.StringConditionType
import dev.karmakrafts.skroll.config.extension.ConfigExtension
import dev.karmakrafts.skroll.config.override.LoggerNameOverrideCondition
import dev.karmakrafts.skroll.config.override.SerializableOverride
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
    fun emptyFileCreatesDefaultConfig() {
        val emptySource = Buffer()
        emptySource.writeString("{}")
        (val initialLevel, val initialEnableState, val appenders) = SerializableConfig.load(emptySource).asConfig()
        assertEquals(Level.default, initialLevel)
        assertTrue(initialEnableState)
        assertTrue(appenders.isEmpty())
    }

    /** Checks that a JSON TRACE setting becomes the runtime initial level. */
    @Test
    fun initialLevelIsSetCorrectly() {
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
    fun initialEnableStateIsSetCorrectly() {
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

    /** Merging keeps appender and override order and transfers shared descriptions to the merged owner. */
    @Test
    fun mergingConfigsConcatenatesAppendersAndOverridesAndReassignsOwnership() {
        val firstAppender = ConsoleAppender(Value("first"), Value("default"))
        val secondAppender = ConsoleAppender(Value("second"), Value("default"))
        val firstOverride = SerializableOverride(
            LoggerNameOverrideCondition(Value(StringConditionType.EQUALS), Value("first")), level = Value(Level.TRACE)
        )
        val secondOverride = SerializableOverride(
            LoggerNameOverrideCondition(Value(StringConditionType.EQUALS), Value("second")), enableState = Value(false)
        )
        val first = SerializableConfig(appenders = listOf(firstAppender), overrides = listOf(firstOverride))
        val second = SerializableConfig(appenders = listOf(secondAppender), overrides = listOf(secondOverride))
        val merged = first + second

        assertEquals(listOf(firstAppender, secondAppender), merged.appenders)
        assertEquals(listOf(firstOverride, secondOverride), merged.overrides)
        assertSame(firstAppender, merged.appenders[0])
        assertSame(secondAppender, merged.appenders[1])
        for (appender in merged.appenders) assertSame(merged, appender.config)
        for (override in merged.overrides) {
            assertSame(merged, override.config)
            assertSame(merged, override.condition.config)
        }
        assertEquals(listOf(firstAppender), first.appenders)
        assertEquals(listOf(secondAppender), second.appenders)
    }

    /** Verifies console-description conversion preserves the pattern and selects the default formatter. */
    @Test
    fun consoleAppenderIsParsedCorrectly() {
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

    /** Exercises polymorphic override loading, ownership, nullable settings, and runtime predicates. */
    @Test
    fun jsonOverridesPreserveNullableSettingsAndMatchLoggerContext() {
        val source = Buffer()
        source.writeString(
            """
            {
              "overrides": [
                {
                  "condition": {"type": "logger_name", "condition": "STARTS_WITH", "value": "service."},
                  "level": "TRACE",
                  "enabled": false
                },
                {
                  "condition": {"type": "logger_name", "condition": "EQUALS", "value": "other"},
                  "enabled": true
                }
              ]
            }
            """.trimIndent()
        )
        val serializable = SerializableConfig.load(source)
        for (override in serializable.overrides) {
            assertSame(serializable, override.config)
            assertSame(serializable, override.condition.config)
        }
        val overrides = serializable.asConfig().overrides
        assertEquals(2, overrides.size)
        assertEquals(Level.TRACE, overrides[0].level)
        assertEquals(false, overrides[0].enableState)
        assertTrue(overrides[0].condition(Logger("service.worker"), Level.INFO, null))
        assertFalse(overrides[0].condition(Logger("other"), Level.INFO, null))
        assertNull(overrides[1].level)
        assertEquals(true, overrides[1].enableState)
        assertTrue(overrides[1].condition(Logger("other"), Level.INFO, null))
        assertFalse(overrides[1].condition(Logger("service.worker"), Level.INFO, null))
    }

    /** Unknown formatter names skip only their own appender, while registered references resolve normally. */
    @Test
    fun appenderConversionSkipsUnknownFormattersWithoutDroppingValidAppenders() {
        SerializableConfig uses ConfigExtension {
            registerProvider("core-config-test.pattern") { "{{level}} {{message}}" }
            registerProvider("core-config-test.name") { "resolved-console" }
        }
        val source = Buffer()
        source.writeString(
            """
            {
              "appenders": [
                {"type": "console", "pattern": "{{message}}", "formatter": "core-config-test.missing"},
                {"type": "console", "pattern": "{core-config-test.pattern}", "formatter": "default", "name": "{core-config-test.name}"}
              ]
            }
            """.trimIndent()
        )
        val appender = SerializableConfig.load(source).asConfig().appenders.single()
        assertEquals("resolved-console", appender.name)
        assertEquals("{{level}} {{message}}", appender.pattern)
        assertSame(Backend.defaultFormatter, appender.formatter)
    }
}