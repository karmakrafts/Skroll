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

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.config.ConfigSpec
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.ContextBuilder
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.backend.DefaultBackend
import dev.karmakrafts.skroll.config.consoleAppender
import kotlinx.coroutines.test.TestScope
import org.jetbrains.annotations.TestOnly
import kotlin.concurrent.atomics.AtomicReference

/**
 * A specialized [Backend] for testing purposes.
 *
 * This backend provides utilities to easily configure and use Lognity in tests,
 * including support for [TestScope] and temporary configuration changes.
 */
@TestOnly
object TestBackend : Backend by DefaultBackend {
    @PublishedApi
    internal val _testScope: AtomicReference<TestScope?> = AtomicReference(null)

    /**
     * The current [TestScope] used by the backend.
     */
    inline var testScope: TestScope?
        get() = _testScope.load()
        set(value) {
            _testScope.store(value)
        }

    init { // Increase to debug level for tests by default
        configSpec = {
            // --- DO NOT CHANGE THIS! ---
            // We explicitly don't want systemConsoleAppender here because it may print to stderr,
            // which can mess with test report generation in Gradle.
            consoleAppender(
                "{{levelColor}}>> {{levelSymbol}} {{hh}}:{{mm}}:{{ss}}.{{SSS}} [{{threadId}}/{{coroutineName}}][{{name}}] {{message}}{{r}}"
            )
            // ---------------------------
            level = Level.DEBUG
        }
    }

    /**
     * Executes the given [block] with a temporary configuration.
     *
     * @param config The [ConfigSpec] to apply for the duration of the block.
     * @param block The block of code to execute.
     * @return The result of the [block].
     */
    inline fun <reified R> withTestConfig( // @formatter:off
        crossinline config: ConfigSpec,
        block: () -> R
    ): R { // @formatter:on
        val oldConfig = configSpec
        return try {
            configSpec = {
                oldConfig()
                config()
            }
            block()
        }
        finally {
            configSpec = oldConfig
        }
    }

    /**
     * Executes the given [block] within a [TestScope] and a temporary configuration.
     *
     * This function sets the [testScope] for the duration of the block and applies
     * the provided [config].
     *
     * @param config The [ConfigSpec] to apply for the duration of the block.
     * @param block The block of code to execute.
     * @return The result of the [block].
     */
    context(scope: TestScope) suspend inline fun <reified R> withTestScope( // @formatter:off
        crossinline config: ConfigSpec = {},
        block: suspend TestScope.() -> R
    ): R { // @formatter:on
        val oldConfig = configSpec
        return try {
            configSpec = {
                oldConfig()
                config()
            }
            testScope = scope
            block(scope)
        }
        finally {
            configSpec = oldConfig
            testScope = null
        }
    }

    /**
     * Sets up the test context for the given [ContextBuilder].
     *
     * This adds a default logger name "CUT" and the current [testScope] (if present)
     * to the context.
     */
    context(builder: ContextBuilder)
    fun setupTestContext() = with(builder) {
        value(Name("CUT"))
        testScope?.let(::TestScopeElement)?.let(::value)
    }

    /**
     * Creates a new [Logger] with the given name and context.
     *
     * If [testScope] is present, it returns an [AsyncTestLogger] to handle
     * asynchronous logging in tests (e.g., for Karma).
     *
     * @param name The name of the logger.
     * @param contextSpec The [ContextSpec] to configure the logger's context.
     * @return A new [Logger] instance.
     */
    override fun createLogger(name: String?, contextSpec: ContextSpec): Logger {
        if (testScope != null) { // If we in a test scope, use async test logger for console workaround
            return AsyncTestLogger(Config(configSpec), Context {
                this@TestBackend.contextSpec(this)
                setupTestContext()
                contextSpec()
                name?.let(::Name)?.let(::value)
            })
        }
        return DefaultBackend.createLogger(name) {
            setupTestContext()
            contextSpec()
        }
    }
}