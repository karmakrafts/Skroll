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

package dev.karmakrafts.skroll.java

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.invoke
import dev.karmakrafts.skroll.api.marker.Marker
import java.util.logging.LogRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import java.util.logging.Level as JavaLevel

class JavaLoggerAdapterTest {
    @Test
    fun `all severity conversions preserve documented mappings`() {
        assertEquals(listOf(JavaLevel.FINEST, JavaLevel.FINE, JavaLevel.INFO, JavaLevel.WARNING,
            JavaLevel.SEVERE, JavaLevel.SEVERE), Level.entries.map { it.asJavaLevel() })
        val levels = listOf(JavaLevel.ALL, JavaLevel.FINEST, JavaLevel.FINER, JavaLevel.FINE,
            JavaLevel.CONFIG, JavaLevel.INFO, JavaLevel.WARNING, JavaLevel.SEVERE, JavaLevel.OFF)
        assertEquals(listOf(Level.TRACE, Level.TRACE, Level.TRACE, Level.DEBUG, Level.INFO,
            Level.INFO, Level.WARN, Level.ERROR, Level.FATAL), levels.map { it.asSkrollLevel() })
    }

    @Test
    fun `name level updates and raw record messages delegate`() {
        val logger = RecordingLogger()
        val adapter = logger.asJavaLogger()
        assertEquals("java-adapter", adapter.name)
        adapter.level = JavaLevel.WARNING
        assertEquals(Level.WARN, logger.level)
        adapter.level = null
        assertEquals(Level.WARN, logger.level)
        logger.level = Level.DEBUG
        assertEquals(JavaLevel.FINE, adapter.level)
        val record = LogRecord(JavaLevel.SEVERE, "raw {0}").apply { parameters = arrayOf("parameter") }
        adapter.log(record)
        assertEquals(listOf(Level.ERROR to "raw {0}"), logger.events)
    }

    @Test
    fun `supplier logging follows current delegate threshold lazily`() {
        val logger = RecordingLogger()
        val adapter = logger.asJavaLogger()
        logger.level = Level.ERROR
        var evaluated = 0
        assertFalse(adapter.isLoggable(JavaLevel.INFO))
        adapter.info { evaluated++; "filtered" }
        assertEquals(0, evaluated)
        logger.level = Level.DEBUG
        assertTrue(adapter.isLoggable(JavaLevel.INFO))
        adapter.info { evaluated++; "accepted" }
        assertEquals(1, evaluated)
        assertEquals(listOf(Level.INFO to "accepted"), logger.events)
        logger.isEnabled = false
        assertFalse(adapter.isLoggable(JavaLevel.SEVERE))
        adapter.severe { evaluated++; "disabled" }
        assertEquals(1, evaluated)
    }

    @Test
    fun `OFF records are never logged or evaluated`() {
        val logger = RecordingLogger()
        val adapter = logger.asJavaLogger()
        assertFalse(adapter.isLoggable(JavaLevel.OFF))
        adapter.log(JavaLevel.OFF) { error("OFF supplier was evaluated") }
        adapter.log(LogRecord(JavaLevel.OFF, "off record"))
        assertTrue(logger.events.isEmpty())
    }

    @Test
    fun `OFF threshold suppresses all logging until a level is set`() {
        val logger = RecordingLogger()
        val adapter = logger.asJavaLogger()
        adapter.level = JavaLevel.OFF
        assertEquals(JavaLevel.OFF, adapter.level)
        for (level in listOf(JavaLevel.ALL, JavaLevel.INFO, JavaLevel.SEVERE, JavaLevel.OFF)) {
            assertFalse(adapter.isLoggable(level))
            adapter.log(level) { error("Disabled supplier was evaluated") }
            adapter.log(LogRecord(level, "disabled record"))
        }
        adapter.level = null
        assertEquals(JavaLevel.OFF, adapter.level)
        assertTrue(logger.events.isEmpty())
        adapter.level = JavaLevel.INFO
        adapter.info { "enabled again" }
        assertEquals(listOf(Level.INFO to "enabled again"), logger.events)
        assertTrue(logger.isEnabled)
    }

    private class RecordingLogger : Logger {
        override val config = Config {}
        override val context = Context { value(Logger.Name("java-adapter")) }
        override var level = Level.TRACE
        override var isEnabled = true
        val events = mutableListOf<Pair<Level, String>>()
        override fun log(level: Level, message: MessageProvider) = log(null, level, message)
        override fun log(marker: Marker?, level: Level, message: MessageProvider) {
            if (isEnabled && level >= this.level) events += level to message(this).toString()
        }
    }
}