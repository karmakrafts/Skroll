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

package dev.karmakrafts.skroll.appender

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.NoopLogger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.logger.DefaultMarker
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

@OptIn(ExperimentalLoggingApi::class)
class AbstractAppenderTest {
    private class DestinationException(val destination: String) : IllegalStateException("$destination failed")

    @Test
    fun suspendOperationsDelegateAllArgumentsAndFlush() = runTest {
        val expectedMarker = DefaultMarker("key", "name", true)
        var appends = 0
        var flushes = 0
        val appender = object : AbstractAppender() {
            override val name: String? = null
            override val pattern: String = "{{message}}"
            override val formatter: Formatter = Formatter.identity

            override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
                assertSame(NoopLogger, logger)
                assertEquals(Level.WARN, level)
                assertEquals("message", message)
                assertSame(expectedMarker, marker)
                ++appends
            }

            override fun flush() {
                ++flushes
            }
        }
        appender.appendSuspend(NoopLogger, Level.WARN, "message", expectedMarker)
        appender.flushSuspend()
        assertEquals(1, appends)
        assertEquals(1, flushes)
    }

    @Test
    fun suspendOperationsPropagateDestinationFailures() = runTest {
        val failure = DestinationException("destination")
        val appender = object : AbstractAppender() {
            override val name: String? = null
            override val pattern: String = "{{message}}"
            override val formatter: Formatter = Formatter.identity

            override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
                throw failure
            }

            override fun flush() {
                throw failure
            }
        }
        assertSame(failure, assertFailsWith<DestinationException> {
            appender.appendSuspend(NoopLogger, Level.INFO, "message", null)
        })
        assertSame(failure, assertFailsWith<DestinationException> { appender.flushSuspend() })
    }
}