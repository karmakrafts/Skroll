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

package dev.karmakrafts.skroll.api.backend

import dev.karmakrafts.skroll.api.config.ConfigSpec
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.NoopLogger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.api.marker.NoopMarker
import kotlinx.coroutines.CoroutineScope
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Initial backend that supplies shared no-op loggers and markers without configuring output.
 *
 * Defaults are WARN severity, identity formatting, and a dark console theme. Configuration and
 * context setters, scope-provider changes, and shutdown hooks are ignored; logger creation does
 * not evaluate the supplied context specification.
 */
object NoopBackend : Backend {
    override val name: String = "NOOP"
    override val defaultLevel: Level = Level.WARN
    override val overrideLevel: Level? = null
    override val defaultFormatter: Formatter = Formatter.identity
    override val coroutineScope: CoroutineScope = CoroutineScope(EmptyCoroutineContext)
    override val consoleColorScheme: ConsoleColorScheme = ConsoleColorScheme.DARK

    override var configSpec: ConfigSpec
        get() = {}
        set(_) {}

    override var contextSpec: ContextSpec
        get() = {}
        set(_) {}

    override fun addShutdownHook(hook: () -> Unit) = Unit

    override fun createMarker(key: String, name: String, isEnabled: Boolean): Marker = NoopMarker

    override fun createLogger(name: String?, contextSpec: ContextSpec): Logger = NoopLogger

    override fun setCoroutineScopeProvider(provider: () -> CoroutineScope) = Unit
}
