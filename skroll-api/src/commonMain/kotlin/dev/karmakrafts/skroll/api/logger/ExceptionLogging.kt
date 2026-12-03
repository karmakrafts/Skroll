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

import dev.karmakrafts.skroll.api.marker.Marker

/**
 * Log a TRACE level message with an optional [throwable] stack trace appended.
 *
 * @receiver Logger instance used to emit the log entry.
 * @param throwable The exception whose stack trace will be appended. If `null`, a placeholder text is used.
 * @param marker Optional [Marker] that can be used by backends/filters to tag the log entry.
 * @param message Message builder executed in an [MessageScope]. The returned value is converted to `String`.
 */
inline fun Logger.trace( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    trace(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Log a DEBUG level message with an optional [throwable] stack trace appended.
 *
 * @receiver Logger instance used to emit the log entry.
 * @param throwable The exception whose stack trace will be appended. If `null`, a placeholder text is used.
 * @param marker Optional [Marker] that can be used by backends/filters to tag the log entry.
 * @param message Message builder executed in an [MessageScope]. The returned value is converted to `String`.
 */
inline fun Logger.debug( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    debug(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Log an INFO level message with an optional [throwable] stack trace appended.
 *
 * @receiver Logger instance used to emit the log entry.
 * @param throwable The exception whose stack trace will be appended. If `null`, a placeholder text is used.
 * @param marker Optional [Marker] that can be used by backends/filters to tag the log entry.
 * @param message Message builder executed in an [MessageScope]. The returned value is converted to `String`.
 */
inline fun Logger.info( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    info(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Log a WARN level message with an optional [throwable] stack trace appended.
 *
 * @receiver Logger instance used to emit the log entry.
 * @param throwable The exception whose stack trace will be appended. If `null`, a placeholder text is used.
 * @param marker Optional [Marker] that can be used by backends/filters to tag the log entry.
 * @param message Message builder executed in an [MessageScope]. The returned value is converted to `String`.
 */
inline fun Logger.warn( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    warn(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Log an ERROR level message with an optional [throwable] stack trace appended.
 *
 * @receiver Logger instance used to emit the log entry.
 * @param throwable The exception whose stack trace will be appended. If `null`, a placeholder text is used.
 * @param marker Optional [Marker] that can be used by backends/filters to tag the log entry.
 * @param message Message builder executed in an [MessageScope]. The returned value is converted to `String`.
 */
inline fun Logger.error( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) {
    error(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Log a FATAL level message with an optional [throwable] stack trace appended.
 *
 * @receiver Logger instance used to emit the log entry.
 * @param throwable The exception whose stack trace will be appended. If `null`, a placeholder text is used.
 * @param marker Optional [Marker] that can be used by backends/filters to tag the log entry.
 * @param message Message builder executed in an [MessageScope]. The returned value is converted to `String`.
 */
inline fun Logger.fatal( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    fatal(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}