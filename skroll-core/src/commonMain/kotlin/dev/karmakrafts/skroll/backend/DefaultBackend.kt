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

package dev.karmakrafts.skroll.backend

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.ConsoleColorScheme
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.config.ConfigSpec
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.systemLogAppender
import dev.karmakrafts.skroll.format.SimpleFormatter
import dev.karmakrafts.skroll.logger.DefaultLogger
import dev.karmakrafts.skroll.logger.DefaultMarker
import dev.karmakrafts.skroll.util.ShutdownHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.concurrent.atomics.AtomicReference

internal expect fun getDefaultLogLevel(): Level
internal expect fun getOverrideLogLevel(): Level?
internal expect fun getConsoleColorScheme(): ConsoleColorScheme

internal expect fun createSystemConsoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter,
    filter: Filter,
    name: String?
): Appender // @formatter:on

internal expect fun createSystemLogAppender( // @formatter:off
    pattern: String,
    formatter: Formatter,
    filter: Filter,
    name: String?
): Appender // @formatter:on

/**
 * Skroll's concrete logging backend, creating [DefaultLogger] and [DefaultMarker] instances.
 *
 * Platform implementations choose startup levels, console colors, and system output.
 * New loggers receive a configuration built from the current specification and a
 * context combining the backend specification, the caller's specification, and
 * finally the optional logger name. The initial configuration uses system-log output
 * and [SimpleFormatter.default].
 *
 * The coroutine scope is initialized once on first access. Set a custom provider
 * before that access; the built-in provider registers cancellation at shutdown.
 */
object DefaultBackend : Backend {
    override val name: String = "Skroll"
    override val defaultLevel: Level = getDefaultLogLevel()
    override val overrideLevel: Level? = getOverrideLogLevel()
    override val consoleColorScheme: ConsoleColorScheme = getConsoleColorScheme()

    private val coroutineScopeProvider: AtomicReference<() -> CoroutineScope> = AtomicReference {
        val supervisorJob = SupervisorJob()
        ShutdownHandler.register(supervisorJob::cancel, priority = 100)
        CoroutineScope(Dispatchers.Default + supervisorJob + CoroutineName("Skroll"))
    }

    override val coroutineScope: CoroutineScope by lazy( // @formatter:off
        mode = LazyThreadSafetyMode.SYNCHRONIZED,
        initializer = coroutineScopeProvider.load(),
    ) // @formatter:on

    private val _configSpec: AtomicReference<ConfigSpec> = AtomicReference {
        systemLogAppender(
            "{{levelColor}}>> {{levelSymbol}} {{hh}}:{{mm}}:{{ss}}.{{SSS}} [{{threadId}}/{{coroutineName}}][{{name}}] {{message}}{{r}}",
        )
    }

    override var configSpec: ConfigSpec
        get() = _configSpec.load()
        set(value) {
            _configSpec.store(value)
        }

    private val _contextSpec: AtomicReference<ContextSpec> = AtomicReference {}

    override var contextSpec: ContextSpec
        get() = _contextSpec.load()
        set(value) {
            _contextSpec.store(value)
        }

    override val defaultFormatter: Formatter get() = SimpleFormatter.default

    override fun addShutdownHook(hook: () -> Unit) = ShutdownHandler.register(hook)

    override fun createMarker(key: String, name: String, isEnabled: Boolean): Marker {
        return DefaultMarker(key, name, isEnabled)
    }

    override fun createLogger(name: String?, contextSpec: ContextSpec): Logger {
        return DefaultLogger(
            Config(configSpec),
            Context {
                this@DefaultBackend.contextSpec(this)
                contextSpec()
                name?.let(::Name)?.let(::value)
            },
        )
    }

    override fun setCoroutineScopeProvider(provider: () -> CoroutineScope) {
        coroutineScopeProvider.store(provider)
    }
}
