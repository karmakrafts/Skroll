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
 * An interface which provides functions to log to all appenders of
 * this instance.
 */
interface Logger {
    companion object {
        /**
         * The default configuration specification used when creating new logger instances
         * without explicitly providing a configuration.
         *
         * This property delegates to the current [Backend]'s defaultConfigSpec.
         * Changing this value affects all subsequently created loggers that don't specify
         * their own configuration.
         *
         * @see ConfigBuilder
         */
        var defaultConfig: ConfigBuilder.() -> Unit
            get() = Backend.configSpec
            set(value) {
                Backend.configSpec = value
            }
    }

    /** The name of any given [Logger] instance */
    data class Name(val name: String) : Element { // @formatter:off
        companion object Key : Context.Key<Name>
        override val key: Context.Key<*> = Key
    } // @formatter:on

    /** The name of the coroutine this Logger was created/derived in */
    data class CoroutineName(val name: String) : Element { // @formatter:off
        companion object Key : Context.Key<CoroutineName>
        override val key: Context.Key<*> = Key
    } // @formatter:on

    /** The default marker of all messages logged by a given [Logger] */
    data class DefaultMarker(val marker: Marker) : Element { // @formatter:off
        companion object Key : Context.Key<DefaultMarker>
        override val key: Context.Key<*> = Key
    } // @formatter:on

    /**
     * The immutable configuration of this logger instance.
     */
    val config: Config

    /**
     * The immutable context of this logger instance.
     * Contains metadata as specified in the trailing closure of [Logger].
     */
    val context: Context

    /**
     * The current log level of this logger instance.
     * This may be changed at any time from any thread.
     */
    var level: Level

    /**
     * If true, this logger will forward all messages to its appenders,
     * otherwise all messages will be omitted for this logger instance.
     */
    var isEnabled: Boolean

    /**
     * Log a message at the given level to all appenders.
     * If the given level is less than [Logger.level], the message will be omitted.
     *
     * @param level The level at which to report the message.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun log(level: Level, message: MessageProvider)

    /**
     * Log a message at the given level to all appenders.
     * If the given level is less than [Logger.level], the message will be omitted.
     * Additionally, if the given marker is disabled, this message will be omitted as well.
     *
     * @param marker The marker with which to tag the logged message if not null.
     * @param level The level at which to report the message.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun log(marker: Marker?, level: Level, message: MessageProvider)

    /**
     * Log a message at the [Level.TRACE] level if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(Level.TRACE, message)
     * ```
     *
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun trace(message: MessageProvider) = log(Level.TRACE, message)

    /**
     * Log a message at the [Level.DEBUG] level if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(Level.DEBUG, message)
     * ```
     *
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun debug(message: MessageProvider) = log(Level.DEBUG, message)

    /**
     * Log a message at the [Level.INFO] level if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(Level.INFO, message)
     * ```
     *
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun info(message: MessageProvider) = log(Level.INFO, message)

    /**
     * Log a message at the [Level.WARN] level if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(Level.WARN, message)
     * ```
     *
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun warn(message: MessageProvider) = log(Level.WARN, message)

    /**
     * Log a message at the [Level.ERROR] level if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(Level.ERROR, message)
     * ```
     *
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun error(message: MessageProvider) = log(Level.ERROR, message)

    /**
     * Log a message at the [Level.FATAL] level if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(Level.FATAL, message)
     * ```
     *
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun fatal(message: MessageProvider) = log(Level.FATAL, message)

    /**
     * Log a message at the [Level.TRACE] level with the given marker if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(marker, Level.TRACE, message)
     * ```
     *
     * @param marker The marker with which to tag the logged message if not null.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun trace(marker: Marker?, message: MessageProvider) = log(marker, Level.TRACE, message)

    /**
     * Log a message at the [Level.DEBUG] level with the given marker if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(marker, Level.DEBUG, message)
     * ```
     *
     * @param marker The marker with which to tag the logged message if not null.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun debug(marker: Marker?, message: MessageProvider) = log(marker, Level.DEBUG, message)

    /**
     * Log a message at the [Level.INFO] level with the given marker if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(marker, Level.INFO, message)
     * ```
     *
     * @param marker The marker with which to tag the logged message if not null.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun info(marker: Marker?, message: MessageProvider) = log(marker, Level.INFO, message)

    /**
     * Log a message at the [Level.WARN] level with the given marker if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(marker, Level.WARN, message)
     * ```
     *
     * @param marker The marker with which to tag the logged message if not null.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun warn(marker: Marker?, message: MessageProvider) = log(marker, Level.WARN, message)

    /**
     * Log a message at the [Level.ERROR] level with the given marker if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(marker, Level.ERROR, message)
     * ```
     *
     * @param marker The marker with which to tag the logged message if not null.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun error(marker: Marker?, message: MessageProvider) = log(marker, Level.ERROR, message)

    /**
     * Log a message at the [Level.FATAL] level with the given marker if enabled.
     * Semantically equal to
     * ```kotlin
     * logger.log(marker, Level.FATAL, message)
     * ```
     *
     * @param marker The marker with which to tag the logged message if not null.
     * @param message An ANSI-string closure which returns any object whose [toString] function will be invoked.
     */
    fun fatal(marker: Marker?, message: MessageProvider) = log(marker, Level.FATAL, message)

    /**
     * Flushes all underlying appenders of this logger instance.
     * See [Appender.flush].
     */
    fun flush() {
        for (appender in config.appenders) {
            appender.flush()
        }
    }
}

/**
 * Creates a new [Logger] instance with the given name and context.
 *
 * @param name The name of the newly created logger instance.
 * @param contextSpec The [Context] applied to the newly created logger instance.
 * @return A new logger instance with the given name.
 */
fun Logger(name: String? = null, contextSpec: ContextSpec = {}): Logger {
    return Backend.createLogger(name, contextSpec)
}

/**
 * Creates a new [Logger] that derives from this instance.
 *
 * The derived logger keeps the same name as this logger (if any) and starts with a copy
 * of this logger's Context. The provided contextSpec is then applied on top, allowing you
 * to add or override context values for the derived instance without mutating the original.
 *
 * Typical use-cases are scoping loggers with request/operation specific metadata while
 * preserving the base logger's configuration and name.
 *
 * @param contextSpec A Context builder that augments the copied context for the derived logger.
 * @return A new Logger sharing the same name and configuration, with an extended Context.
 */
inline fun Logger.derive(crossinline contextSpec: ContextSpec): Logger {
    val name = context[Name]?.name
    return Backend.createLogger(name) {
        valuesFrom(context)
        contextSpec()
    }
}