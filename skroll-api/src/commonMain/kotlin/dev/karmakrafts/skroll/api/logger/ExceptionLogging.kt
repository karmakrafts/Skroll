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
 * Submits a [Level.TRACE] message followed by `: ` and a stack trace through the marker overload.
 *
 * The combined text is built inside the submitted provider, not before submission.
 *
 * @param throwable Exception rendered with [Throwable.stackTraceToString], or `null` to append `Stacktrace
 *   unavailable`.
 * @param marker Marker passed to the logger, `null` by default.
 * @param message Provider whose result is interpolated before the stack trace.
 */
inline fun Logger.trace( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    trace(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Submits a [Level.DEBUG] message followed by `: ` and a stack trace through the marker overload.
 *
 * The combined text is built inside the submitted provider, not before submission.
 *
 * @param throwable Exception rendered with [Throwable.stackTraceToString], or `null` to append `Stacktrace
 *   unavailable`.
 * @param marker Marker passed to the logger, `null` by default.
 * @param message Provider whose result is interpolated before the stack trace.
 */
inline fun Logger.debug( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    debug(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Submits a [Level.INFO] message followed by `: ` and a stack trace through the marker overload.
 *
 * The combined text is built inside the submitted provider, not before submission.
 *
 * @param throwable Exception rendered with [Throwable.stackTraceToString], or `null` to append `Stacktrace
 *   unavailable`.
 * @param marker Marker passed to the logger, `null` by default.
 * @param message Provider whose result is interpolated before the stack trace.
 */
inline fun Logger.info( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    info(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Submits a [Level.WARN] message followed by `: ` and a stack trace through the marker overload.
 *
 * The combined text is built inside the submitted provider, not before submission.
 *
 * @param throwable Exception rendered with [Throwable.stackTraceToString], or `null` to append `Stacktrace
 *   unavailable`.
 * @param marker Marker passed to the logger, `null` by default.
 * @param message Provider whose result is interpolated before the stack trace.
 */
inline fun Logger.warn( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    warn(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Submits a [Level.ERROR] message followed by `: ` and a stack trace through the marker overload.
 *
 * The combined text is built inside the submitted provider, not before submission.
 *
 * @param throwable Exception rendered with [Throwable.stackTraceToString], or `null` to append `Stacktrace
 *   unavailable`.
 * @param marker Marker passed to the logger, `null` by default.
 * @param message Provider whose result is interpolated before the stack trace.
 */
inline fun Logger.error( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) {
    error(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}

/**
 * Submits a [Level.FATAL] message followed by `: ` and a stack trace through the marker overload.
 *
 * The combined text is built inside the submitted provider, not before submission.
 *
 * @param throwable Exception rendered with [Throwable.stackTraceToString], or `null` to append `Stacktrace
 *   unavailable`.
 * @param marker Marker passed to the logger, `null` by default.
 * @param message Provider whose result is interpolated before the stack trace.
 */
inline fun Logger.fatal( // @formatter:off
    throwable: Throwable?,
    marker: Marker? = null,
    crossinline message: MessageProvider
) { // @formatter:on
    fatal(marker) { "${message()}: ${throwable?.stackTraceToString() ?: "Stacktrace unavailable"}" }
}