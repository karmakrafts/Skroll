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

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.config.ConfigBuilder
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.Context.Element
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker

/**
 * Logging facade exposing configuration, metadata, mutable state, and message submission.
 *
 * The backend supplies the implementation and is responsible for evaluating message providers,
 * applying thresholds and overrides, and dispatching to appenders. Convenience severity methods
 * delegate to [log] without evaluating the provider themselves.
 */
interface Logger {
    /** Access to the selected backend's default logger configuration specification. */
    companion object {
        /** Delegates reads and writes to [Backend.configSpec]; effects on logger creation depend on that backend. */
        var defaultConfig: ConfigBuilder.() -> Unit
            get() = Backend.configSpec
            set(value) {
                Backend.configSpec = value
            }
    }

    /**
     * Logger-name metadata stored under its companion key.
     *
     * @property name Logger name carried in the context.
     */
    data class Name(val name: String) : Element { // @formatter:off
        /** Typed context key for [Name] metadata. */
        companion object Key : Context.Key<Name>
        override val key: Context.Key<*> = Key
    } // @formatter:on

    /**
     * Coroutine-name metadata, propagated by [deriveSuspend] when a coroutine name is available.
     *
     * @property name Coroutine name carried in the context; not a live lookup of the current coroutine.
     */
    data class CoroutineName(val name: String) : Element { // @formatter:off
        /** Typed context key for [CoroutineName] metadata. */
        companion object Key : Context.Key<CoroutineName>
        override val key: Context.Key<*> = Key
    } // @formatter:on

    /**
     * Metadata specifying a logger's default marker for backend implementations that honor it.
     *
     * @property marker Marker to use by default.
     */
    data class DefaultMarker(val marker: Marker) : Element { // @formatter:off
        /** Typed context key for [DefaultMarker] metadata. */
        companion object Key : Context.Key<DefaultMarker>
        override val key: Context.Key<*> = Key
    } // @formatter:on

    /** Configuration associated with this logger, including destinations and initial state. */
    val config: Config

    /** Structured metadata associated with this logger. */
    val context: Context

    /** Current severity threshold; backend overrides may adjust its effective value for an event. */
    var level: Level

    /** Current logger enable state, subject to the backend's conditional override policy. */
    var isEnabled: Boolean

    /**
     * Submits [message] at [level] without an explicit marker.
     *
     * The implementation decides acceptance using logger state and configuration, and whether to
     * apply a default marker from the context. Providers can return any nullable message value.
     */
    fun log(level: Level, message: MessageProvider)

    /**
     * Submits [message] at [level] with the supplied nullable [marker].
     *
     * The implementation applies logger and marker enablement, level thresholds, overrides, and
     * destination filters. A marker being enabled is not itself a guarantee that output is emitted.
     */
    fun log(marker: Marker?, level: Level, message: MessageProvider)

    /** Submits [message] through [log] at [Level.TRACE] without an explicit marker. */
    fun trace(message: MessageProvider) = log(Level.TRACE, message)

    /** Submits [message] through [log] at [Level.DEBUG] without an explicit marker. */
    fun debug(message: MessageProvider) = log(Level.DEBUG, message)

    /** Submits [message] through [log] at [Level.INFO] without an explicit marker. */
    fun info(message: MessageProvider) = log(Level.INFO, message)

    /** Submits [message] through [log] at [Level.WARN] without an explicit marker. */
    fun warn(message: MessageProvider) = log(Level.WARN, message)

    /** Submits [message] through [log] at [Level.ERROR] without an explicit marker. */
    fun error(message: MessageProvider) = log(Level.ERROR, message)

    /** Submits [message] through [log] at [Level.FATAL] without an explicit marker. */
    fun fatal(message: MessageProvider) = log(Level.FATAL, message)

    /** Submits [message] through [log] at [Level.TRACE] with the supplied nullable [marker]. */
    fun trace(marker: Marker?, message: MessageProvider) = log(marker, Level.TRACE, message)

    /** Submits [message] through [log] at [Level.DEBUG] with the supplied nullable [marker]. */
    fun debug(marker: Marker?, message: MessageProvider) = log(marker, Level.DEBUG, message)

    /** Submits [message] through [log] at [Level.INFO] with the supplied nullable [marker]. */
    fun info(marker: Marker?, message: MessageProvider) = log(marker, Level.INFO, message)

    /** Submits [message] through [log] at [Level.WARN] with the supplied nullable [marker]. */
    fun warn(marker: Marker?, message: MessageProvider) = log(marker, Level.WARN, message)

    /** Submits [message] through [log] at [Level.ERROR] with the supplied nullable [marker]. */
    fun error(marker: Marker?, message: MessageProvider) = log(marker, Level.ERROR, message)

    /** Submits [message] through [log] at [Level.FATAL] with the supplied nullable [marker]. */
    fun fatal(marker: Marker?, message: MessageProvider) = log(marker, Level.FATAL, message)

    /**
     * Calls [Appender.flush] on each configured destination in order, even when this logger is disabled.
     *
     * Exceptions propagate immediately, so later destinations are not flushed if an earlier one throws.
     */
    fun flush() {
        for (appender in config.appenders) {
            appender.flush()
        }
    }
}

/**
 * Obtains a logger from the currently selected [Backend].
 *
 * @param name Requested name, or `null` for backend-defined naming.
 * @param contextSpec Per-call metadata specification passed to the backend.
 * @return The backend-provided logger; a fresh allocation is not guaranteed.
 */
fun Logger(name: String? = null, contextSpec: ContextSpec = {}): Logger {
    return Backend.createLogger(name, contextSpec)
}

/**
 * Obtains a logger through the current backend using this logger's name and copied context mappings.
 *
 * Within the supplied builder, existing context is added first and [contextSpec] is applied last,
 * so it can replace existing metadata by key. Configuration and mutable level or enable state
 * are not copied: the current backend determines them. Context elements themselves are shared.
 *
 * @param contextSpec Additional or replacement metadata for the resulting logger.
 * @return The logger returned by [Backend.createLogger].
 */
inline fun Logger.derive(crossinline contextSpec: ContextSpec): Logger {
    val name = context[Name]?.name
    return Backend.createLogger(name) {
        valuesFrom(context)
        contextSpec()
    }
}