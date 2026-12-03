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

package dev.karmakrafts.skroll.api.format

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.datetime.LocalDateTime

/**
 * A function which represents a transformation applied for a given template variable
 * in the log pattern.
 */
@Suppress("NOTHING_TO_INLINE")
fun interface Formatter {
    companion object {
        /**
         * A formatter that returns the input string unchanged.
         * This identity formatter can be used as a base for building more complex formatters
         * or when no formatting is desired.
         */
        val identity: Formatter = Formatter { _, _, _, content, _, _ -> content.toString() }

        /**
         * The default formatter provided by the current log backend.
         */
        inline val default: Formatter get() = Backend.defaultFormatter
    }

    /**
     * Transforms the given string and replaces all occurrences
     * of the template variable associated with this format element.
     *
     * @param logger The logger instance associated with this format element.
     * @param appender The appender invoking this formatter
     * @param level The level at which the message will be logged.
     * @param content The raw content of the message.
     * @param marker The log marker the message being formatted is tagged with.
     * @return The transformed string or the original string if no template variable was replaced.
     */
    operator fun invoke( // @formatter:off
        logger: Logger,
        appender: Appender,
        level: Level,
        content: Any,
        marker: Marker?,
        timestamp: LocalDateTime
    ): String // @formatter:on
}