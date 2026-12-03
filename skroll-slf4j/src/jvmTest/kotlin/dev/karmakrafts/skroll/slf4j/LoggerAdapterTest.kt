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

package dev.karmakrafts.skroll.slf4j

import dev.karmakrafts.skroll.api.appender.FakeAppender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.NoopBackend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.config.ConfigSpec
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.invoke
import dev.karmakrafts.skroll.api.marker.Marker
import java.lang.reflect.Proxy
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LoggerAdapterTest {
    @AfterTest
    fun cleanup() = Backend.reset()

    @Test
    fun plainMessagesRetainEverySeverityAndLoggerName() {
        val logger = RecordingLogger()
        val adapter = logger.asSlf4jLogger()
        adapter.trace("trace")
        adapter.debug("debug")
        adapter.info("info")
        adapter.warn("warn")
        adapter.error("error")
        assertEquals("adapter", adapter.name)
        assertEquals(Level.entries.take(5), logger.events.map { it.first })
        assertEquals(listOf("trace", "debug", "info", "warn", "error"), logger.events.map { it.second })
        assertSame(logger, adapter.asSkrollLogger())
    }

    @Test
    fun formattingIsDeferredAndMarkerIdentityIsPreserved() {
        val logger = RecordingLogger()
        val adapter = logger.asSlf4jLogger()
        var evaluated = 0
        val argument = object {
            override fun toString(): String {
                evaluated++
                return "value"
            }
        }
        logger.level = Level.ERROR
        adapter.debug("{}", argument)
        assertEquals(0, evaluated)
        val marker = TestMarker()
        adapter.error(marker.asSlf4jMarker(), "{} {}", argument, 42)
        assertEquals(listOf(Level.ERROR to "value 42"), logger.events)
        assertSame(marker, logger.lastMarker)
        assertSame(marker, marker.asSlf4jMarker().asSkrollMarker())
        assertEquals(1, evaluated)
    }

    @Test
    fun enabledChecksFollowMutableThresholdLoggerAndMarkerState() {
        val logger = RecordingLogger()
        val adapter = logger.asSlf4jLogger()
        val marker = TestMarker()
        for (threshold in Level.entries) {
            logger.level = threshold
            assertEquals(threshold <= Level.TRACE, adapter.isTraceEnabled)
            assertEquals(threshold <= Level.DEBUG, adapter.isDebugEnabled)
            assertEquals(threshold <= Level.INFO, adapter.isInfoEnabled)
            assertEquals(threshold <= Level.WARN, adapter.isWarnEnabled)
            assertEquals(threshold <= Level.ERROR, adapter.isErrorEnabled)
        }
        logger.level = Level.TRACE
        marker.isEnabled = false
        assertFalse(adapter.isInfoEnabled(marker.asSlf4jMarker()))
        logger.isEnabled = false
        assertFalse(adapter.isTraceEnabled)
        assertFalse(adapter.isDebugEnabled)
        assertFalse(adapter.isInfoEnabled)
        assertFalse(adapter.isWarnEnabled)
        assertFalse(adapter.isErrorEnabled)
    }

    @Test
    fun reverseAdapterSupportsEmptyAppenderConfigurationAndFatalMapping() {
        Backend.set(object : Backend by NoopBackend {
            override val defaultLevel = Level.TRACE
            override var configSpec: ConfigSpec = {}
        })
        val calls = mutableListOf<Pair<String, String>>()
        val delegate = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(org.slf4j.Logger::class.java)) { _, method, args ->
            when {
                method.name == "getName" -> "external"
                method.name.startsWith("is") -> true
                else -> {
                    calls += method.name to args!![0].toString()
                    null
                }
            }
        } as org.slf4j.Logger
        val adapter = delegate.asSkrollLogger()
        for (level in Level.entries) adapter.log(level) { level.name }
        assertEquals(listOf("trace", "debug", "info", "warn", "error", "error"), calls.map { it.first })
        assertEquals(Level.entries.map { it.name }, calls.map { it.second })
        var evaluated = false
        adapter.isEnabled = false
        adapter.error { evaluated = true; "disabled" }
        adapter.isEnabled = true
        adapter.level = Level.ERROR
        adapter.debug { evaluated = true; "filtered" }
        adapter.error(TestMarker().apply { isEnabled = false }) { evaluated = true; "marker" }
        assertFalse(evaluated)
        assertEquals(6, calls.size)
        assertTrue(adapter.isEnabled)
    }

    @Test
    fun reverseAdapterDoesNotEvaluateMessagesWhenDisabled() {
        Backend.set(object : Backend by NoopBackend {
            override var configSpec: ConfigSpec = { appender(FakeAppender()) }
        })
        val delegate = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(org.slf4j.Logger::class.java)) { _, method, _ ->
            when (method.name) {
                "getName" -> "external"
                else -> error("Disabled logger reached SLF4J: ${method.name}")
            }
        } as org.slf4j.Logger
        val adapter = delegate.asSkrollLogger()
        adapter.isEnabled = false
        adapter.error { error("Disabled message was evaluated") }
    }

    @Test
    fun varargFormattingPreservesNullArgumentsAndIgnoresTrailingThrowable() {
        val logger = RecordingLogger()
        val adapter = logger.asSlf4jLogger()
        val arguments = arrayOf(null, 42, "value", IllegalStateException("cause"))
        adapter.info("{} {} {}", *arguments)
        adapter.warn(TestMarker().asSlf4jMarker(), "{} {} {}", *arguments)
        assertEquals(listOf(Level.INFO to "null 42 value", Level.WARN to "null 42 value"), logger.events)
    }

    @Test
    fun throwableOverloadsRetainMessageAndSeverityWithoutAppendingCause() {
        val logger = RecordingLogger()
        val adapter = logger.asSlf4jLogger()
        val cause = IllegalStateException("cause")
        adapter.trace("trace", cause)
        adapter.debug("debug", cause)
        adapter.info("info", cause)
        adapter.warn("warn", cause)
        adapter.error("error", cause)
        assertEquals(Level.entries.take(5), logger.events.map { it.first })
        assertEquals(listOf("trace", "debug", "info", "warn", "error"), logger.events.map { it.second })
    }

    private class TestMarker : Marker {
        override val key = "marker"
        override val name = "Marker"
        override var isEnabled = true
    }

    private class RecordingLogger : Logger {
        override val config = Config {}
        override val context = Context { value(Logger.Name("adapter")) }
        override var level = Level.TRACE
        override var isEnabled = true
        val events = mutableListOf<Pair<Level, String>>()
        var lastMarker: Marker? = null
        override fun log(level: Level, message: MessageProvider) = log(null, level, message)
        override fun log(marker: Marker?, level: Level, message: MessageProvider) {
            if (!isEnabled || level < this.level || marker?.isEnabled == false) return
            lastMarker = marker
            events += level to message(this).toString()
        }
    }
}