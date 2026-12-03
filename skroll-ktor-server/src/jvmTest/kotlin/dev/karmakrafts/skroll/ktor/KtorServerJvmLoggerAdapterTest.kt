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

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.invoke
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.slf4j.asSlf4jMarker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

class KtorServerJvmLoggerAdapterTest {
    @Test
    fun slf4jOverloadsPreserveMarkersFormattingAndLaziness() {
        val logger = RecordingLogger()
        val adapter = logger.asKtorServerLogger()
        val marker = object : Marker {
            override val key = "ktor"
            override val name = "Ktor"
            override var isEnabled = true
        }
        assertEquals("server", adapter.name)
        adapter.warn(marker.asSlf4jMarker(), "{} {}", "request", 42)
        assertEquals(Level.WARN to "request 42", logger.event)
        assertSame(marker, logger.lastMarker)
        logger.level = Level.ERROR
        adapter.debug("{}", object {
            override fun toString(): String = error("Disabled message was formatted")
        })
        assertEquals(Level.WARN to "request 42", logger.event)
        marker.isEnabled = false
        assertFalse(adapter.isErrorEnabled(marker.asSlf4jMarker()))
        logger.isEnabled = false
        assertFalse(adapter.isErrorEnabled)
    }

    @Test
    fun throwableOverloadsRetainMessageAndSeverityWithoutAppendingCause() {
        val logger = RecordingLogger()
        val adapter = logger.asKtorServerLogger()
        val cause = IllegalStateException("cause")
        adapter.trace("trace", cause)
        assertEquals(Level.TRACE to "trace", logger.event)
        adapter.debug("debug", cause)
        assertEquals(Level.DEBUG to "debug", logger.event)
        adapter.info("info", cause)
        assertEquals(Level.INFO to "info", logger.event)
        adapter.warn("warn", cause)
        assertEquals(Level.WARN to "warn", logger.event)
        adapter.error("error", cause)
        assertEquals(Level.ERROR to "error", logger.event)
    }

    @Test
    fun enabledChecksFollowEveryThresholdAndAcceptNullMarkers() {
        val logger = RecordingLogger()
        val adapter = logger.asKtorServerLogger()
        for (threshold in Level.entries) {
            logger.level = threshold
            assertEquals(threshold <= Level.TRACE, adapter.isTraceEnabled)
            assertEquals(threshold <= Level.DEBUG, adapter.isDebugEnabled)
            assertEquals(threshold <= Level.INFO, adapter.isInfoEnabled)
            assertEquals(threshold <= Level.WARN, adapter.isWarnEnabled)
            assertEquals(threshold <= Level.ERROR, adapter.isErrorEnabled)
            assertEquals(adapter.isTraceEnabled, adapter.isTraceEnabled(null))
            assertEquals(adapter.isDebugEnabled, adapter.isDebugEnabled(null))
            assertEquals(adapter.isInfoEnabled, adapter.isInfoEnabled(null))
            assertEquals(adapter.isWarnEnabled, adapter.isWarnEnabled(null))
            assertEquals(adapter.isErrorEnabled, adapter.isErrorEnabled(null))
        }
    }

    private class RecordingLogger : Logger {
        override val config = Config {}
        override val context = Context { value(Logger.Name("server")) }
        override var level = Level.TRACE
        override var isEnabled = true
        var event: Pair<Level, String>? = null
        var lastMarker: Marker? = null
        override fun log(level: Level, message: MessageProvider) = log(null, level, message)
        override fun log(marker: Marker?, level: Level, message: MessageProvider) {
            if (!isEnabled || level < this.level || marker?.isEnabled == false) return
            lastMarker = marker
            event = level to message(this).toString()
        }
    }
}