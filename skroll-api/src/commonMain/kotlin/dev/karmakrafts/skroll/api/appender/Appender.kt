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

package dev.karmakrafts.skroll.api.appender

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker

/**
 * Destination contract for log output, with formatting metadata and an acceptance filter.
 *
 * The facade defines no I/O pipeline: the backend and appender implementation determine how
 * formatting, filtering, buffering, and output are performed.
 */
interface Appender {
    /** Optional identifier for referencing this destination; configuration builders reject duplicate non-null names. */
    val name: String?

    /** Formatter associated with this destination for turning message content and event metadata into text. */
    val formatter: Formatter

    /** Formatting pattern exposed to [formatter]; supported syntax is formatter-specific. */
    val pattern: String

    /** Acceptance predicate for this destination; the default accepts every message. */
    val filter: Filter get() = Filter.always

    /**
     * Writes a log event to this destination according to the implementation's output policy.
     *
     * @param logger Source logger and its configuration and context.
     * @param level Severity of the event.
     * @param message Message text supplied by the logging pipeline.
     * @param marker Event marker, or `null` for an unmarked event.
     */
    fun append(logger: Logger, level: Level, message: String, marker: Marker?)

    /**
     * Suspending output entry point for the same event data as [append].
     *
     * Implementations may suspend for I/O; this contract does not automatically delegate to [append].
     *
     * @param logger Source logger and its configuration and context.
     * @param level Severity of the event.
     * @param message Message text supplied by the logging pipeline.
     * @param marker Event marker, or `null` for an unmarked event.
     */
    @ExperimentalLoggingApi
    suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?)

    /** Requests that buffered output be flushed. The default does nothing; [Logger.flush] invokes this method. */
    fun flush() = Unit

    /**
     * Suspending flush hook for implementations with asynchronous I/O.
     *
     * The default does nothing and does not call [flush].
     */
    @ExperimentalLoggingApi
    suspend fun flushSuspend() = Unit
}
