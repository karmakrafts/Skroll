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

import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.appender.ConsoleAppender
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class ConfigBuilderExtensionsTest {
    @Test
    fun consoleAppenderRegistersTheCommonImplementationWithSuppliedOptions() {
        val filter = Filter { _, _, _, _ -> false }
        val config = Config {
            consoleAppender("custom pattern", Formatter.identity, filter, "console")
        }
        val appender = assertIs<ConsoleAppender>(config.appenders.single())
        assertEquals("custom pattern", appender.pattern)
        assertEquals("console", appender.name)
        assertSame(Formatter.identity, appender.formatter)
        assertSame(filter, appender.filter)
    }

    @Test
    fun platformAppenderBuildersPreserveOptionsAndRegistrationOrder() {
        val config = Config {
            systemConsoleAppender("console pattern", Formatter.identity, name = "console")
            systemLogAppender("log pattern", Formatter.identity, name = "log")
        }
        assertEquals(listOf("console", "log"), config.appenders.map { it.name })
        assertEquals(listOf("console pattern", "log pattern"), config.appenders.map { it.pattern })
        config.appenders.forEach { assertSame(Formatter.identity, it.formatter) }
    }
}