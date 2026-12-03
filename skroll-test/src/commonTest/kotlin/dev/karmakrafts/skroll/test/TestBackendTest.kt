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

package dev.karmakrafts.skroll.test

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.appender.FakeAppender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class TestBackendTest {
    @BeforeTest
    fun setup() = Backend.set(TestBackend)

    @AfterTest
    fun cleanup() {
        TestBackend.testScope = null
        Backend.reset()
    }

    @Test
    fun temporaryConfigurationComposesAndRestoresAfterFailure() {
        val original = TestBackend.configSpec
        assertFailsWith<IllegalStateException> {
            TestBackend.withTestConfig<Unit>({ level = Level.ERROR }) {
                assertEquals(Level.ERROR, Config(TestBackend.configSpec).initialLevel)
                TestBackend.withTestConfig({ isEnabled = false }) {
                    val config = Config(TestBackend.configSpec)
                    assertEquals(Level.ERROR, config.initialLevel)
                    assertEquals(false, config.initialEnableState)
                }
                assertEquals(true, Config(TestBackend.configSpec).initialEnableState)
                error("failure")
            }
        }
        assertSame(original, TestBackend.configSpec)
    }

    @Test
    fun testScopeAttachesMetadataAndRestoresConfigurationOnFailure() = runTest {
        val original = TestBackend.configSpec
        assertFailsWith<IllegalStateException> {
            TestBackend.withTestScope<Unit>({ level = Level.TRACE }) {
                assertSame(this, TestBackend.testScope)
                val unnamed = Logger()
                assertEquals("CUT", unnamed.context[Logger.Name]?.name)
                assertSame(this, unnamed.context[TestScopeElement]?.scope)
                assertEquals(Level.TRACE, unnamed.level)
                val named = Logger("explicit") { value(Logger.Name("context")) }
                assertEquals("explicit", named.context[Logger.Name]?.name)
                error("failure")
            }
        }
        assertSame(original, TestBackend.configSpec)
        assertNull(TestBackend.testScope)
        assertNull(Logger().context[TestScopeElement])
    }

    @Test
    fun testLoggerDelegatesLevelsMarkersAndLazyFiltering() {
        val events = mutableListOf<Triple<Level, String, Marker?>>()
        val recorder = object : Appender by FakeAppender() {
            override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
                events += Triple(level, message, marker)
            }
        }
        TestBackend.withTestConfig({ level = Level.TRACE; appender(recorder) }) {
            val logger = Logger("recording")
            val marker = Marker("test-backend-recording")
            for (level in Level.entries) logger.log(marker, level) { level.name }
            assertEquals(Level.entries.toList(), events.map { it.first })
            assertEquals(Level.entries.map { it.name }, events.map { it.second })
            events.forEach { assertSame(marker, it.third) }
            var evaluated = 0
            logger.level = Level.ERROR
            logger.debug { evaluated++; "filtered" }
            marker.isEnabled = false
            logger.error(marker) { evaluated++; "marker" }
            logger.isEnabled = false
            logger.fatal { evaluated++; "disabled" }
            assertEquals(0, evaluated)
            assertEquals(6, events.size)
        }
    }

    @Test
    fun temporaryConfigurationReturnsResultAndRestoresAfterSuccess() {
        val original = TestBackend.configSpec
        val result = TestBackend.withTestConfig({ level = Level.WARN }) {
            assertEquals(Level.WARN, Logger().level)
            "result"
        }
        assertEquals("result", result)
        assertSame(original, TestBackend.configSpec)
    }

    @Test
    fun testScopeReturnsResultAndRestoresAfterSuccess() = runTest {
        val original = TestBackend.configSpec
        val result = TestBackend.withTestScope({ isEnabled = false }) {
            val logger = Logger()
            assertEquals(false, logger.isEnabled)
            assertSame(this, logger.context[TestScopeElement]?.scope)
            "result"
        }
        assertEquals("result", result)
        assertSame(original, TestBackend.configSpec)
        assertNull(TestBackend.testScope)
    }

    @Test
    fun loggerContextOverridesDefaultNameOutsideTestScope() {
        assertEquals("CUT", Logger().context[Logger.Name]?.name)
        assertEquals("context", Logger { value(Logger.Name("context")) }.context[Logger.Name]?.name)
        assertEquals("explicit", Logger("explicit") { value(Logger.Name("context")) }.context[Logger.Name]?.name)
        assertNull(Logger().context[TestScopeElement])
    }

    @Test
    fun testContextUsesScopeElementKeyAndAllowsCallerOverrides() = runTest {
        TestBackend.withTestScope {
            val context = Context {
                TestBackend.setupTestContext()
                value(Logger.Name("context"))
            }
            val element = context[TestScopeElement]
            assertEquals("context", context[Logger.Name]?.name)
            assertSame(this, element?.scope)
            assertSame(TestScopeElement, element?.key)
        }
        val context = Context { TestBackend.setupTestContext() }
        assertEquals("CUT", context[Logger.Name]?.name)
        assertNull(context[TestScopeElement])
    }
}