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

package dev.karmakrafts.skroll.api.logger

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.NoopBackend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.api.marker.NoopMarker
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class LoggerTest {
    private class RecordingLogger : Logger {
        override val config: Config = Config()
        override val context: Context = Context {}
        override var level: Level = Level.TRACE
        override var isEnabled: Boolean = true
        val levels = ArrayList<Level>()
        val markers = ArrayList<Marker?>()
        val providers = ArrayList<MessageProvider>()

        override fun log(level: Level, message: MessageProvider) {
            levels += level
            providers += message
        }

        override fun log(marker: Marker?, level: Level, message: MessageProvider) {
            markers += marker
            log(level, message)
        }
    }

    @AfterTest
    fun tearDown() {
        Backend.reset()
    }

    @Test
    fun convenienceMethodsForwardSeverityWithoutEvaluatingProviders() {
        val logger = RecordingLogger()
        val message: MessageProvider = { error("Must remain lazy") }
        logger.trace(message)
        logger.debug(message)
        logger.info(message)
        logger.warn(message)
        logger.error(message)
        logger.fatal(message)
        assertEquals<List<Level>>(Level.entries, logger.levels)
        assertEquals(emptyList(), logger.markers)
        logger.providers.forEach { assertSame(message, it) }
    }

    @Test
    fun markedConvenienceMethodsForwardTheMarkerAndProvider() {
        val logger = RecordingLogger()
        val message: MessageProvider = { error("Must remain lazy") }
        logger.trace(NoopMarker, message)
        logger.debug(NoopMarker, message)
        logger.info(NoopMarker, message)
        logger.warn(NoopMarker, message)
        logger.error(NoopMarker, message)
        logger.fatal(NoopMarker, message)
        assertEquals<List<Level>>(Level.entries, logger.levels)
        assertEquals<List<Marker?>>(List(Level.entries.size) { NoopMarker }, logger.markers)
        logger.providers.forEach { assertSame(message, it) }
    }

    @Test
    fun nullableMarkerIsForwardedUnchanged() {
        val logger = RecordingLogger()
        logger.info(null) { error("Must remain lazy") }
        assertEquals(listOf(Level.INFO), logger.levels)
        assertEquals<List<Marker?>>(listOf(null), logger.markers)
    }

    @Test
    fun factoryAndDeriveDelegateToBackendWithContextOverrides() {
        val result = RecordingLogger()
        var requestedName: String? = null
        var requestedContext: Context? = null
        Backend.set(object : Backend by NoopBackend {
            override fun createLogger(name: String?, contextSpec: ContextSpec): Logger {
                requestedName = name
                requestedContext = Context(contextSpec)
                return result
            }
        })
        assertSame(result, Logger("factory") { value(Logger.Name("metadata")) })
        assertEquals("factory", requestedName)
        assertEquals("metadata", requestedContext?.get(Logger.Name)?.name)

        val original = object : Logger by result {
            override val context: Context = Context {
                value(Logger.Name("original"))
                value(Logger.DefaultMarker(NoopMarker))
            }
        }
        assertSame(result, original.derive { value(Logger.Name("replacement")) })
        assertEquals("original", requestedName)
        assertEquals("replacement", requestedContext?.get(Logger.Name)?.name)
        assertSame(NoopMarker, requestedContext?.get(Logger.DefaultMarker)?.marker)
        assertEquals("original", original.context[Logger.Name]?.name)

        assertSame(result, Logger())
        assertNull(requestedName)
    }

    @Test
    fun noopLoggerNeverEvaluatesMessageProviders() {
        for (level in Level.entries) {
            NoopLogger.log(level) { error("No-op message evaluated") }
            NoopLogger.log(NoopMarker, level) { error("No-op marked message evaluated") }
        }
        NoopLogger.flush()
    }
}