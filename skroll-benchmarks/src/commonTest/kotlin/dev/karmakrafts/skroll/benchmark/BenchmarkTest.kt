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

package dev.karmakrafts.skroll.benchmark

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.NoopLogger
import dev.karmakrafts.skroll.api.logger.invoke
import dev.karmakrafts.skroll.api.marker.Marker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BenchmarkTest {
    @Test
    fun `logger benchmark submits one info event through current API`() {
        var calls = 0
        val recordingLogger = object : Logger {
            override val config = NoopLogger.config
            override val context = NoopLogger.context
            override var level: Level = Level.TRACE
            override var isEnabled: Boolean = true

            override fun log(level: Level, message: MessageProvider) {
                ++calls
                assertEquals(Level.INFO, level)
                assertEquals("001100 010010 011110 100001 101101 110011", message(this))
            }

            override fun log(marker: Marker?, level: Level, message: MessageProvider) {
                error("Benchmark must use markerless logging")
            }
        }
        val benchmark = object : AbstractLoggerBenchmark<Logger>() {
            override val logger: Logger = recordingLogger
        }
        benchmark.run()
        assertEquals(1, calls)
    }

    @Test
    fun `appender benchmark supplies enabled trace logger and unmarked info event`() {
        var calls = 0
        val destination = object : Appender {
            override val name: String? = null
            override val pattern: String = "{{message}}"
            override val formatter: Formatter = Formatter.identity

            override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
                ++calls
                assertTrue(logger.isEnabled)
                assertEquals(Level.TRACE, logger.level)
                assertEquals(Level.INFO, level)
                assertEquals("001100 010010 011110 100001 101101 110011", message)
                assertNull(marker)
            }

            @ExperimentalLoggingApi
            override suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?) {
                error("Benchmark must use synchronous append")
            }
        }
        val benchmark = object : AbstractAppenderBenchmark<Appender>() {
            override val appender: Appender = destination
        }
        benchmark.run()
        assertEquals(1, calls)
    }
}