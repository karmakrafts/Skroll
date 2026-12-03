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

package dev.karmakrafts.skroll.api.logger

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.marker.Marker
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks severity, marker propagation, and stack-trace text in the throwable logging extensions. */
class ExceptionLoggingTest {
    private class CapturedLog(
        val level: Level, val marker: Marker?, val message: String
    )

    private class TestLogger : Logger {
        override val context: Context = Context {}
        override val config: Config = Config()
        override var level: Level = Level.TRACE
        override var isEnabled: Boolean = true

        val logs = mutableListOf<CapturedLog>()

        override fun log(level: Level, message: MessageProvider) {
            logs.add(CapturedLog(level, null, message(this).toString()))
        }

        override fun log(marker: Marker?, level: Level, message: MessageProvider) {
            logs.add(CapturedLog(level, marker, message(this).toString()))
        }
    }

    private val logger: TestLogger = TestLogger()

    private object TestMarker : Marker {
        override val key: String = "test-key"
        override val name: String = "test-name"
        override var isEnabled: Boolean = true
    }

    /** Clears captured log events before each throwable-extension test. */
    @BeforeTest
    fun setUp() {
        logger.logs.clear()
    }

    /** Checks TRACE severity, marker forwarding, and exception details appended after the message prefix. */
    @Test
    fun `trace with throwable and marker`() {
        val exception = RuntimeException("Test exception")
        logger.trace(exception, TestMarker) { "Trace message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.TRACE, log.level)
        assertEquals(TestMarker, log.marker)
        println(log.message)
        assertTrue(log.message.startsWith("Trace message: "))
        assertTrue(log.message.contains("RuntimeException"))
        assertTrue(log.message.contains("Test exception"))
    }

    /** Checks TRACE severity and the exact fallback text when no throwable is supplied. */
    @Test
    fun `trace with null throwable`() {
        logger.trace(throwable = null) { "Trace message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.TRACE, log.level)
        assertEquals("Trace message: Stacktrace unavailable", log.message)
    }

    /** Checks DEBUG severity, marker forwarding, and exception details appended after the message prefix. */
    @Test
    fun `debug with throwable and marker`() {
        val exception = RuntimeException("Test exception")
        logger.debug(exception, TestMarker) { "Debug message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.DEBUG, log.level)
        assertEquals(TestMarker, log.marker)
        assertTrue(log.message.startsWith("Debug message: "))
        assertTrue(log.message.contains("RuntimeException"))
        assertTrue(log.message.contains("Test exception"))
    }

    /** Checks DEBUG severity and the exact fallback text when no throwable is supplied. */
    @Test
    fun `debug with null throwable`() {
        logger.debug(throwable = null) { "Debug message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.DEBUG, log.level)
        assertEquals("Debug message: Stacktrace unavailable", log.message)
    }

    /** Checks INFO severity, marker forwarding, and exception details appended after the message prefix. */
    @Test
    fun `info with throwable and marker`() {
        val exception = RuntimeException("Test exception")
        logger.info(exception, TestMarker) { "Info message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.INFO, log.level)
        assertEquals(TestMarker, log.marker)
        assertTrue(log.message.startsWith("Info message: "))
        assertTrue(log.message.contains("RuntimeException"))
        assertTrue(log.message.contains("Test exception"))
    }

    /** Checks INFO severity and the exact fallback text when no throwable is supplied. */
    @Test
    fun `info with null throwable`() {
        logger.info(throwable = null) { "Info message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.INFO, log.level)
        assertEquals("Info message: Stacktrace unavailable", log.message)
    }

    /** Checks WARN severity, marker forwarding, and exception details appended after the message prefix. */
    @Test
    fun `warn with throwable and marker`() {
        val exception = RuntimeException("Test exception")
        logger.warn(exception, TestMarker) { "Warn message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.WARN, log.level)
        assertEquals(TestMarker, log.marker)
        assertTrue(log.message.startsWith("Warn message: "))
        assertTrue(log.message.contains("RuntimeException"))
        assertTrue(log.message.contains("Test exception"))
    }

    /** Checks WARN severity and the exact fallback text when no throwable is supplied. */
    @Test
    fun `warn with null throwable`() {
        logger.warn(throwable = null) { "Warn message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.WARN, log.level)
        assertEquals("Warn message: Stacktrace unavailable", log.message)
    }

    /** Checks ERROR severity, marker forwarding, and exception details appended after the message prefix. */
    @Test
    fun `error with throwable and marker`() {
        val exception = RuntimeException("Test exception")
        logger.error(exception, TestMarker) { "Error message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.ERROR, log.level)
        assertEquals(TestMarker, log.marker)
        assertTrue(log.message.startsWith("Error message: "))
        assertTrue(log.message.contains("RuntimeException"))
        assertTrue(log.message.contains("Test exception"))
    }

    /** Checks ERROR severity and the exact fallback text when no throwable is supplied. */
    @Test
    fun `error with null throwable`() {
        logger.error(throwable = null) { "Error message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.ERROR, log.level)
        assertEquals("Error message: Stacktrace unavailable", log.message)
    }

    /** Checks FATAL severity, marker forwarding, and exception details appended after the message prefix. */
    @Test
    fun `fatal with throwable and marker`() {
        val exception = RuntimeException("Test exception")
        logger.fatal(exception, TestMarker) { "Fatal message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.FATAL, log.level)
        assertEquals(TestMarker, log.marker)
        assertTrue(log.message.startsWith("Fatal message: "))
        assertTrue(log.message.contains("RuntimeException"))
        assertTrue(log.message.contains("Test exception"))
    }

    /** Checks FATAL severity and the exact fallback text when no throwable is supplied. */
    @Test
    fun `fatal with null throwable`() {
        logger.fatal(throwable = null) { "Fatal message" }

        assertEquals(1, logger.logs.size)
        val log = logger.logs[0]
        assertEquals(Level.FATAL, log.level)
        assertEquals("Fatal message: Stacktrace unavailable", log.message)
    }
}
