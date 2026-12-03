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
 * Interface representing a log appender, which is responsible for outputting log messages
 * to a specific destination (e.g., console, file, network, etc.).
 *
 * Appenders receive formatted log messages and write them to their respective output targets.
 * Each appender has a formatter that controls how messages are formatted before being appended,
 * and typically works with a filter to determine which messages should be processed.
 */
interface Appender {
    /**
     * The internal name of this appender.
     * This is the name used when referencing appenders in the JSON configuration.
     */
    val name: String?

    /**
     * The formatter used by this appender to transform log messages according to a pattern.
     * The formatter applies the pattern to the raw message content before it is appended.
     */
    val formatter: Formatter

    /**
     * The formatting pattern string used by this appender.
     * This pattern defines how log messages will be structured when output to the destination.
     * The pattern is processed by the formatter to produce the final formatted message.
     */
    val pattern: String

    /**
     * The filter applied to all messages passed into this appender instance.
     * This should drop any unwanted messages from actually being written by this appender.
     */
    val filter: Filter get() = Filter.always

    /**
     * Appends a log message to the appender's destination.
     *
     * @param logger The logger instance that generated this log message.
     * @param level The log level of the message.
     * @param message The formatted message content to be appended.
     * @param marker An optional marker that can be used for additional filtering or processing.
     */
    fun append(logger: Logger, level: Level, message: String, marker: Marker?)

    /**
     * Same as [append], but allows suspending the calling coroutine when the underlying
     * IO would usually block.
     */
    @ExperimentalLoggingApi
    suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?)

    /**
     * Allows flushing the underlying IO of this appender implementation if present.
     * Will be invoked when calling [Logger.flush].
     */
    fun flush() = Unit

    /**
     * Same as [flush], but allows suspending the calling coroutines when the underlying
     * IO would usually block.
     */
    @ExperimentalLoggingApi
    suspend fun flushSuspend() = Unit
}
