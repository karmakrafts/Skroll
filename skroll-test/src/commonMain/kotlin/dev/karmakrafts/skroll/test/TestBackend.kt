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
 * Test-oriented Skroll backend that delegates to [DefaultBackend].
 *
 * Installs a debug-level console configuration on initialization. Loggers receive a default
 * name of `CUT` and, while [testScope] is set, a [TestScopeElement] and platform-specific
 * test logger. Install this backend with [Backend.set] before creating test loggers.
 *
 * Configuration and [testScope] are shared state; overlapping test blocks are not isolated.
 */
@TestOnly
object TestBackend : Backend by DefaultBackend {
    @PublishedApi
    internal val _testScope: AtomicReference<TestScope?> = AtomicReference(null)

    /**
     * Scope attached to newly created test loggers, or `null` outside scoped test logging.
     *
     * Setting this selects the test logger path; it does not install this backend globally.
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
     * Runs [block] with [config] applied after the current configuration specification.
     *
     * Restores the previous specification even if [block] throws. This temporarily changes
     * the shared backend configuration rather than creating an isolated backend.
     *
     * @param config Additional configuration for the block.
     * @param block Work to perform with the temporary configuration.
     * @return The value produced by [block].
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
     * Runs [block] in the contextual test scope with additional backend configuration.
     *
     * Sets [testScope] before invoking [block]. On exit, including failure, restores the
     * previous configuration specification and clears [testScope] to `null`; it does not
     * restore an enclosing test scope and is not intended for overlapping or nested use.
     *
     * @param config Configuration applied after the existing specification.
     * @param block Suspending work performed with the contextual scope as its receiver.
     * @return The value produced by [block].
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
     * Adds the default logger name `CUT` to the contextual builder.
     *
     * Also adds [TestScopeElement] when [testScope] is non-null. Logger-specific context
     * is applied afterwards by [createLogger] and can replace these defaults.
     */
    context(builder: ContextBuilder)
    fun setupTestContext() = with(builder) {
        value(Name("CUT"))
        testScope?.let(::TestScopeElement)?.let(::value)
    }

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