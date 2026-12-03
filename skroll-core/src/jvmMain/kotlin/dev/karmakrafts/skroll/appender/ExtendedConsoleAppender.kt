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

package dev.karmakrafts.skroll.appender

import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker

/**
 * JVM console destination that routes accepted events by severity.
 *
 * [Level.ERROR] and higher use [System.err]; lower levels use [System.out]. Each
 * message receives a newline and retains its ANSI sequences. Flushing flushes both streams.
 *
 * @param pattern Template passed to [ConsoleAppender].
 * @param formatter Formatter selected for console output.
 * @param filter Predicate checked before selecting the output stream.
 * @param name Optional appender identifier.
 */
class ExtendedConsoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter,
    filter: Filter,
    name: String? = null
) : ConsoleAppender(pattern, formatter, filter, name) { // @formatter:on
    override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
        if (!filter(logger, level, message, marker)) return
        if (level >= Level.ERROR) System.err.println(message)
        else println(message)
    }

    override fun flush() {
        System.out.flush()
        System.err.flush()
    }
}