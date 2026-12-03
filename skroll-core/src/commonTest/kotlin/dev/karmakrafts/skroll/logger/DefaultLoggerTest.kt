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

package dev.karmakrafts.skroll.logger

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.NoopBackend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.config.OverrideCondition
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DefaultLoggerTest {
    private class RecordingAppender : Appender {
        override val name: String? = null
        override val pattern: String = "{{message}}"
        override val formatter: Formatter = Formatter.identity
        val messages = ArrayList<String>()
        var marker: Marker? = null
        var flushes: Int = 0

        override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
            messages += message
            this.marker = marker
        }

        @ExperimentalLoggingApi
        override suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?) {
            append(logger, level, message, marker)
        }

        override fun flush() {
            ++flushes
        }
    }

    @BeforeTest
    fun setUp() {
        Backend.set(NoopBackend)
    }

    @AfterTest
    fun tearDown() {
        Backend.reset()
    }

    @Test
    fun rejectedEventsDoNotEvaluateMessageProviders() {
        val appender = RecordingAppender()
        val logger = DefaultLogger(Config {
            level = Level.WARN
            appender(appender)
        }, Context {})
        var evaluations = 0
        logger.info { ++evaluations }
        logger.isEnabled = false
        logger.error { ++evaluations }
        logger.isEnabled = true
        logger.error(DefaultMarker("disabled", "disabled", false)) { ++evaluations }
        assertEquals(0, evaluations)
        assertEquals(emptyList(), appender.messages)
    }

    @Test
    fun acceptedEventIsEvaluatedOnceAndDispatchedToEveryAppender() {
        val first = RecordingAppender()
        val second = RecordingAppender()
        val marker = DefaultMarker("request", "Request", true)
        val logger = DefaultLogger(Config {
            level = Level.TRACE
            appender(first)
            appender(second)
        }, Context {})
        var evaluations = 0
        logger.info(marker) {
            ++evaluations
            null
        }
        assertEquals(1, evaluations)
        assertEquals(listOf("null"), first.messages)
        assertEquals(first.messages, second.messages)
        assertSame(marker, first.marker)
        assertSame(marker, second.marker)
    }

    @Test
    fun firstMatchingOverrideControlsThresholdAndEnabledState() {
        val appender = RecordingAppender()
        val logger = DefaultLogger(Config {
            level = Level.FATAL
            isEnabled = false
            appender(appender)
            override {
                applyWhen(OverrideCondition.never)
                level = Level.FATAL
            }
            override {
                applyWhen { _, _, _ -> true }
                level = Level.DEBUG
                enableState = true
            }
            override {
                applyWhen { _, _, _ -> true }
                level = Level.FATAL
                enableState = false
            }
        }, Context {})
        logger.info { "accepted" }
        logger.trace { error("Below overridden threshold") }
        assertEquals(listOf("accepted"), appender.messages)
    }

    @Test
    fun disabledDefaultMarkerSuppressesBothLoggingOverloads() {
        val marker = DefaultMarker("disabled", "Disabled", false)
        val logger = DefaultLogger(Config { level = Level.TRACE }, Context {
            value(Logger.DefaultMarker(marker))
        })
        logger.info { error("Disabled default marker") }
        logger.info(null) { error("Disabled default marker with explicit null") }
    }

    @Test
    fun flushReachesAppendersEvenWhileLoggerIsDisabled() {
        val appender = RecordingAppender()
        val logger = DefaultLogger(Config {
            isEnabled = false
            appender(appender)
        }, Context {})
        logger.flush()
        assertEquals(1, appender.flushes)
    }

    @Test
    fun mutableStateControlsSubsequentEventsAtTheExactThreshold() {
        val appender = RecordingAppender()
        val config = Config {
            level = Level.ERROR
            isEnabled = false
            appender(appender)
        }
        val context = Context {}
        val logger = DefaultLogger(config, context)
        assertSame(config, logger.config)
        assertSame(context, logger.context)
        assertEquals(Level.ERROR, logger.level)
        assertFalse(logger.isEnabled)

        logger.isEnabled = true
        logger.error { "at threshold" }
        logger.warn { error("Below threshold") }
        logger.level = Level.DEBUG
        logger.debug { "new threshold" }
        logger.trace { error("Below new threshold") }
        assertTrue(logger.isEnabled)
        assertEquals(Level.DEBUG, logger.level)
        assertEquals(listOf("at threshold", "new threshold"), appender.messages)
    }

    @Test
    fun backendOverrideAppliesBeforeConfigurationOverride() {
        Backend.set(object : Backend by NoopBackend {
            override val overrideLevel: Level = Level.ERROR
        })
        val appender = RecordingAppender()
        val logger = DefaultLogger(Config {
            level = Level.TRACE
            appender(appender)
        }, Context {})
        logger.warn { error("Below backend threshold") }
        logger.error { "backend threshold" }

        val overridden = DefaultLogger(Config {
            appender(appender)
            override {
                applyWhen { _, _, _ -> true }
                level = Level.DEBUG
            }
        }, Context {})
        overridden.debug { "configuration threshold" }
        assertEquals(listOf("backend threshold", "configuration threshold"), appender.messages)
    }
}