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

package dev.karmakrafts.skroll.slf4j

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.Name
import org.slf4j.Marker
import org.slf4j.helpers.MessageFormatter
import org.slf4j.Logger as Slf4jLogger

/**
 * Exposes a Skroll logger through SLF4J, formatting parameterized messages with [MessageFormatter].
 *
 * Marker overloads convert their marker to Skroll. Throwable overloads use message formatting
 * rather than forwarding a separate throwable. All overloads use their corresponding severity.
 *
 * @property delegate Skroll logger used for level checks, naming, and message delivery.
 */
open class Skroll2Slf4jLoggerAdapter(
    val delegate: Logger
) : Slf4jLogger {
    override fun getName(): String = delegate.context[Name]?.name ?: delegate.toString()

    override fun isTraceEnabled(): Boolean = delegate.isEnabled && delegate.level == Level.TRACE
    override fun isTraceEnabled(marker: Marker?): Boolean = isTraceEnabled && marker?.asSkrollMarker()?.isEnabled != false
    override fun trace(message: String) = delegate.trace { message }

    override fun trace(format: String, arg: Any?) = delegate.trace {
        MessageFormatter.format(format, arg).message
    }

    override fun trace(format: String, arg1: Any?, arg2: Any?) = delegate.trace {
        MessageFormatter.format(format, arg1, arg2).message
    }

    override fun trace(format: String?, vararg arguments: Any?) = delegate.trace {
        MessageFormatter.arrayFormat(format, arguments).message
    }

    override fun trace(message: String, cause: Throwable?) = delegate.trace {
        MessageFormatter.format(message, cause).message
    }

    override fun trace(marker: Marker?, message: String) = delegate.trace(marker?.asSkrollMarker()) { message }

    override fun trace(marker: Marker?, format: String, arg: Any?) = delegate.trace(marker?.asSkrollMarker()) {
        MessageFormatter.format(format, arg).message
    }

    override fun trace(marker: Marker?, format: String, arg1: Any?, arg2: Any?) =
        delegate.trace(marker?.asSkrollMarker()) {
            MessageFormatter.format(format, arg1, arg2).message
        }

    override fun trace(marker: Marker?, format: String, vararg argArray: Any?) =
        delegate.trace(marker?.asSkrollMarker()) {
            MessageFormatter.arrayFormat(format, argArray).message
        }

    override fun trace(marker: Marker?, message: String, cause: Throwable?) = delegate.trace(marker?.asSkrollMarker()) {
        MessageFormatter.format(message, cause).message
    }

    override fun isDebugEnabled(): Boolean = delegate.isEnabled && delegate.level <= Level.DEBUG
    override fun isDebugEnabled(marker: Marker?): Boolean = isDebugEnabled && marker?.asSkrollMarker()?.isEnabled != false
    override fun debug(message: String) = delegate.debug { message }

    override fun debug(format: String, arg: Any?) = delegate.debug {
        MessageFormatter.format(format, arg).message
    }

    override fun debug(format: String, arg1: Any?, arg2: Any?) = delegate.debug {
        MessageFormatter.format(format, arg1, arg2).message
    }

    override fun debug(format: String?, vararg arguments: Any?) = delegate.debug {
        MessageFormatter.arrayFormat(format, arguments).message
    }

    override fun debug(message: String, cause: Throwable?) = delegate.debug {
        MessageFormatter.format(message, cause).message
    }

    override fun debug(marker: Marker?, message: String) = delegate.debug(marker?.asSkrollMarker()) { message }

    override fun debug(marker: Marker?, format: String, arg: Any?) = delegate.debug(marker?.asSkrollMarker()) {
        MessageFormatter.format(format, arg).message
    }

    override fun debug(marker: Marker?, format: String, arg1: Any?, arg2: Any?) =
        delegate.debug(marker?.asSkrollMarker()) {
            MessageFormatter.format(format, arg1, arg2).message
        }

    override fun debug(marker: Marker?, format: String, vararg argArray: Any?) =
        delegate.debug(marker?.asSkrollMarker()) {
            MessageFormatter.arrayFormat(format, argArray).message
        }

    override fun debug(marker: Marker?, message: String, cause: Throwable?) = delegate.debug(marker?.asSkrollMarker()) {
        MessageFormatter.format(message, cause).message
    }

    override fun isInfoEnabled(): Boolean = delegate.isEnabled && delegate.level <= Level.INFO
    override fun isInfoEnabled(marker: Marker?): Boolean = isInfoEnabled && marker?.asSkrollMarker()?.isEnabled != false
    override fun info(message: String) = delegate.info { message }

    override fun info(format: String, arg: Any?) = delegate.info {
        MessageFormatter.format(format, arg).message
    }

    override fun info(format: String, arg1: Any?, arg2: Any?) = delegate.info {
        MessageFormatter.format(format, arg1, arg2).message
    }

    override fun info(format: String?, vararg arguments: Any?) = delegate.info {
        MessageFormatter.arrayFormat(format, arguments).message
    }

    override fun info(message: String, cause: Throwable?) = delegate.info {
        MessageFormatter.format(message, cause).message
    }

    override fun info(marker: Marker?, message: String) = delegate.info(marker?.asSkrollMarker()) { message }

    override fun info(marker: Marker?, format: String, arg: Any?) = delegate.info(marker?.asSkrollMarker()) {
        MessageFormatter.format(format, arg).message
    }

    override fun info(marker: Marker?, format: String, arg1: Any?, arg2: Any?) =
        delegate.info(marker?.asSkrollMarker()) {
            MessageFormatter.format(format, arg1, arg2).message
        }

    override fun info(marker: Marker?, format: String, vararg argArray: Any?) =
        delegate.info(marker?.asSkrollMarker()) {
            MessageFormatter.arrayFormat(format, argArray).message
        }

    override fun info(marker: Marker?, message: String, cause: Throwable?) = delegate.info(marker?.asSkrollMarker()) {
        MessageFormatter.format(message, cause).message
    }

    override fun isWarnEnabled(): Boolean = delegate.isEnabled && delegate.level <= Level.WARN
    override fun isWarnEnabled(marker: Marker?): Boolean = isWarnEnabled && marker?.asSkrollMarker()?.isEnabled != false
    override fun warn(message: String) = delegate.warn { message }

    override fun warn(format: String, arg: Any?) = delegate.warn {
        MessageFormatter.format(format, arg).message
    }

    override fun warn(format: String, arg1: Any?, arg2: Any?) = delegate.warn {
        MessageFormatter.format(format, arg1, arg2).message
    }

    override fun warn(format: String?, vararg arguments: Any?) = delegate.warn {
        MessageFormatter.arrayFormat(format, arguments).message
    }

    override fun warn(message: String, cause: Throwable?) = delegate.warn {
        MessageFormatter.format(message, cause).message
    }

    override fun warn(marker: Marker?, message: String) = delegate.warn(marker?.asSkrollMarker()) { message }

    override fun warn(marker: Marker?, format: String, arg: Any?) = delegate.warn(marker?.asSkrollMarker()) {
        MessageFormatter.format(format, arg).message
    }

    override fun warn(marker: Marker?, format: String, arg1: Any?, arg2: Any?) =
        delegate.warn(marker?.asSkrollMarker()) {
            MessageFormatter.format(format, arg1, arg2).message
        }

    override fun warn(marker: Marker?, format: String, vararg argArray: Any?) =
        delegate.warn(marker?.asSkrollMarker()) {
            MessageFormatter.arrayFormat(format, argArray).message
        }

    override fun warn(marker: Marker?, message: String, cause: Throwable?) = delegate.warn(marker?.asSkrollMarker()) {
        MessageFormatter.format(message, cause).message
    }

    override fun isErrorEnabled(): Boolean = delegate.isEnabled && delegate.level <= Level.ERROR
    override fun isErrorEnabled(marker: Marker?): Boolean = isErrorEnabled && marker?.asSkrollMarker()?.isEnabled != false
    override fun error(message: String) = delegate.error { message }

    override fun error(format: String, arg: Any?) = delegate.error {
        MessageFormatter.format(format, arg).message
    }

    override fun error(format: String, arg1: Any?, arg2: Any?) = delegate.error {
        MessageFormatter.format(format, arg1, arg2).message
    }

    override fun error(format: String?, vararg arguments: Any?) = delegate.error {
        MessageFormatter.arrayFormat(format, arguments).message
    }

    override fun error(message: String, cause: Throwable?) = delegate.error {
        MessageFormatter.format(message, cause).message
    }

    override fun error(marker: Marker?, message: String) = delegate.error(marker?.asSkrollMarker()) { message }

    override fun error(marker: Marker?, format: String, arg: Any?) = delegate.error(marker?.asSkrollMarker()) {
        MessageFormatter.format(format, arg).message
    }

    override fun error(marker: Marker?, format: String, arg1: Any?, arg2: Any?) =
        delegate.error(marker?.asSkrollMarker()) {
            MessageFormatter.format(format, arg1, arg2).message
        }

    override fun error(marker: Marker?, format: String, vararg argArray: Any?) =
        delegate.error(marker?.asSkrollMarker()) {
            MessageFormatter.arrayFormat(format, argArray).message
        }

    override fun error(marker: Marker?, message: String, cause: Throwable?) = delegate.error(marker?.asSkrollMarker()) {
        MessageFormatter.format(message, cause).message
    }
}

/**
 * Exposes this logger through [Skroll2Slf4jLoggerAdapter].
 *
 * If this logger wraps an SLF4J logger, returns that original delegate instead of nesting adapters.
 */
fun Logger.asSlf4jLogger(): Slf4jLogger = when (this) {
    is Slf4j2SkrollLoggerAdapter -> delegate
    else -> Skroll2Slf4jLoggerAdapter(this)
}