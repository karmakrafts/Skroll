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

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.NoopBackend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Checks suspend derivation against a capturing backend and coroutine context metadata. */
class SuspendLoggingTest {
    private class TestLogger(
        override val context: Context,
    ) : Logger {
        override val config: Config = Config()
        override var level: Level = Level.INFO
        override var isEnabled: Boolean = true

        override fun log(level: Level, message: MessageProvider) = Unit
        override fun log(marker: Marker?, level: Level, message: MessageProvider) = Unit
    }

    private var lastCreatedLoggerName: String? = null

    /**
     * Clears the captured name and installs a backend that constructs loggers from the supplied context specification.
     */
    @BeforeTest
    fun setUp() {
        lastCreatedLoggerName = null
        // Set up a mock backend that captures the name and context of created loggers.
        Backend.set(object : Backend by NoopBackend {
            override fun createLogger(name: String?, contextSpec: ContextSpec): Logger {
                lastCreatedLoggerName = name
                return TestLogger(Context(contextSpec))
            }
        })
    }

    /** Checks insertion of the active coroutine name into the derived logger's metadata. */
    @Test
    fun `deriveSuspend propagates CoroutineName from coroutine context`() = runTest {
        val logger = TestLogger(Context { value(Name("original")) })

        // When we are inside a coroutine with a CoroutineName
        withContext(CoroutineName("test-coroutine")) {
            val derived = logger.deriveSuspend()

            // Then that CoroutineName should be automatically added to the logger's context
            val coroutineNameElement = derived.context[Logger.CoroutineName]
            assertNotNull(coroutineNameElement)
            assertEquals("test-coroutine", coroutineNameElement.name)
        }
    }

    /**
     * Checks that derived metadata matches the coroutine name actually supplied by the test runtime, including absence.
     */
    @Test
    fun `deriveSuspend does not set CoroutineName if not present in context`() = runTest {
        val logger = TestLogger(Context { value(Name("original")) })

        // When we call deriveSuspend without a CoroutineName in the current coroutine context
        val derived = logger.deriveSuspend()

        // Then the CoroutineName in the logger's context should match the current context (which might be null or whatever runTest sets)
        val currentName = currentCoroutineContext()[CoroutineName]?.name
        assertEquals(currentName, derived.context[Logger.CoroutineName]?.name)
    }

    /** Checks that derivation passes the source logger's name to the backend factory. */
    @Test
    fun `deriveSuspend propagates logger name`() = runTest {
        val logger = TestLogger(Context { value(Name("my-logger")) })

        // When we derive a logger
        logger.deriveSuspend()

        // Then the name of the original logger should be passed to the backend when creating the new logger
        assertEquals("my-logger", lastCreatedLoggerName)
    }

    /** Checks replacement of an old coroutine name while retaining the source logger name. */
    @Test
    fun `deriveSuspend merges existing context`() = runTest {
        val logger = TestLogger(Context {
            value(Name("original"))
            value(Logger.CoroutineName("old-name"))
        })

        // When we are in a coroutine with a different name
        withContext(CoroutineName("new-name")) {
            val derived = logger.deriveSuspend()

            // Then the new CoroutineName should override the old one, but other context values like Logger.Name should be preserved
            assertEquals("new-name", derived.context[Logger.CoroutineName]?.name)
            assertEquals("original", derived.context[Name]?.name)
        }
    }

    /** Checks that the final context specification can replace copied logger-name metadata. */
    @Test
    fun `deriveSuspend applies contextSpec`() = runTest {
        val logger = TestLogger(Context { value(Name("original")) })

        // When we derive with an additional context specification
        val derived = logger.deriveSuspend {
            value(Name("overridden"))
        }

        // Then that specification should be applied on top of the existing context
        assertEquals("overridden", derived.context[Name]?.name)
    }
}
