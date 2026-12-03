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

package dev.karmakrafts.skroll.api.config

import dev.karmakrafts.skroll.api.appender.FakeAppender
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.sanitization.SanitizationMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class ConfigTest {
    @Test
    fun `same appender is deduplicated but duplicate names are rejected`() {
        val appender = FakeAppender(name = "console")
        val config = Config {
            appender(appender)
            appender(appender)
        }
        assertEquals(listOf(appender), config.appenders)
        assertFailsWith<IllegalArgumentException> {
            Config {
                appender(appender)
                appender(FakeAppender(name = "console"))
            }
        }
    }

    @Test
    fun `unnamed appenders retain insertion order`() {
        val first = FakeAppender()
        val second = FakeAppender()
        val config = Config {
            appender(first)
            appender(second)
        }
        assertEquals(listOf(first, second), config.appenders)
    }

    @Test
    fun `setFrom preserves configuration state and appends destinations`() {
        val first = FakeAppender(name = "first")
        val second = FakeAppender(name = "second")
        val original = Config {
            level = Level.ERROR
            isEnabled = false
            sanitizationMode = SanitizationMode.OBFUSCATE
            appender(second)
            override {
                applyWhen { _, _, _ -> true }
                level = Level.DEBUG
            }
        }
        val copy = Config {
            appender(first)
            setFrom(original)
        }
        assertEquals(Level.ERROR, copy.initialLevel)
        assertFalse(copy.initialEnableState)
        assertEquals(original.sanitizationMode, copy.sanitizationMode)
        assertEquals(listOf(first, second), copy.appenders)
        assertEquals(original.overrides, copy.overrides)
    }
}