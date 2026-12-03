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

package dev.karmakrafts.skroll.ktor

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.NoopLogger
import io.ktor.util.logging.LogLevel
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorLevelExtensionsTest {
    @Test
    fun allSeveritiesMapToKtorLevelsAndAdapterReadsCurrentThreshold() {
        val expected = listOf(LogLevel.TRACE, LogLevel.DEBUG, LogLevel.INFO,
            LogLevel.WARN, LogLevel.ERROR, LogLevel.ERROR)
        assertEquals(expected, Level.entries.map { it.asKtorLevel() })
        val logger = object : Logger by NoopLogger {
            override var level = Level.TRACE
        }
        val adapter = logger.asKtorServerLogger()
        for ((index, level) in Level.entries.withIndex()) {
            logger.level = level
            assertEquals(expected[index], adapter.level)
        }
    }
}