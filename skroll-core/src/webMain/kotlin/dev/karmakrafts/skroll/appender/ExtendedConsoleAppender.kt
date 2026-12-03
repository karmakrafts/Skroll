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

import dev.karmakrafts.skroll.api.ansi.toAnsi
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.util.isChrome
import dev.karmakrafts.skroll.util.isNode

internal external interface Console {
    fun debug(message: String)
    fun info(message: String)
    fun warn(message: String)
    fun error(message: String)
}

@JsName("console")
internal external val console: Console

/**
 * A console appender for web that leverages the JavaScript console's log levels.
 *
 * This appender maps [Level]s to their corresponding `console` methods:
 * - [Level.DEBUG] and [Level.TRACE] -> `console.debug`
 * - [Level.INFO] -> `console.info`
 * - [Level.WARN] -> `console.warn`
 * - [Level.ERROR] and [Level.FATAL] -> `console.error`
 *
 * It also handles ANSI escape codes, preserving them for Chrome and Node.js environments
 * while cleaning them for others.
 *
 * @param pattern The formatting pattern string used by this appender.
 * @param formatter The formatter that produces the final message from [pattern].
 * @param filter A filter that decides whether a given message should be written.
 * @param name Optional name for this appender.
 */
class ExtendedConsoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter,
    filter: Filter,
    name: String? = null
) : ConsoleAppender(pattern, formatter, filter, name) { // @formatter:on
    companion object {
        private val messageProcessor: (String) -> String = when {
            isChrome || isNode -> { message -> message }
            else -> { message -> message.toAnsi().cleanString() }
        }
    }

    override fun append(
        logger: Logger, level: Level, message: String, marker: Marker?
    ) {
        if (!filter(logger, level, message, marker)) return
        // Only Chrome supports ANSI escape codes in the JS console right now
        val processedMessage = messageProcessor(message)
        when (level) {
            Level.DEBUG, Level.TRACE -> console.debug(processedMessage)
            Level.INFO -> console.info(processedMessage)
            Level.WARN -> console.warn(processedMessage)
            Level.ERROR, Level.FATAL -> console.error(processedMessage)
        }
    }
}