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

package dev.karmakrafts.skroll.test

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.appender.FakeAppender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.deriveSuspend
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Exercises synchronous and coroutine-based logging through [TestBackend].
 */
class TestLoggingTest {
    private val events = mutableListOf<Pair<Logger, Level>>()
    private val recorder = object : Appender by FakeAppender() {
        override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
            events += logger to level
        }
    }

    private fun Logger.printTestMessages() {
        trace { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        debug { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        info { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        warn { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        error { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        fatal { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
    }

    /** Installs the shared test backend before each logging scenario. */
    @BeforeTest
    fun setup() {
        Backend.set(TestBackend)
    }

    @AfterTest
    fun cleanup() {
        TestBackend.testScope = null
        Backend.reset()
    }

    /** Checks delivery at every severity through a synchronously created logger. */
    @Test
    fun blockingLoggerDeliversMessagesAtEveryLevel() {
        TestBackend.withTestConfig({ level = Level.TRACE; appender(recorder) }) {
            val logger = Logger()
            for (i in 0..<10) {
                logger.printTestMessages()
            }
            assertEquals(List(10) { Level.entries.toList() }.flatten(), events.map { it.second })
            events.forEach { assertSame(logger, it.first) }
        }
    }

    /** Checks delivery from a child coroutine with its name and test scope captured in the logger context. */
    @Test
    fun scopedLoggerDeliversMessagesWithCoroutineMetadata() = runTest {
        TestBackend.withTestScope({ level = Level.TRACE; appender(recorder) }) {
            val scope = this
            launch(testScheduler + CoroutineName("Test Coroutine")) {
                val logger = Logger().deriveSuspend() // Capture name from current coroutine
                assertEquals("Test Coroutine", logger.context[Logger.CoroutineName]?.name)
                assertSame(scope, logger.context[TestScopeElement]?.scope)
                for (i in 0..<10) {
                    logger.printTestMessages()
                }
                assertEquals(List(10) { Level.entries.toList() }.flatten(), events.map { it.second })
                events.forEach { assertSame(logger, it.first) }
            }.join()
        }
    }
}