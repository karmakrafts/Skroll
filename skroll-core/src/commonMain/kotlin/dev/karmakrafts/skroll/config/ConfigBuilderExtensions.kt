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

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.config.ConfigBuilder
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.appender.ConsoleAppender
import dev.karmakrafts.skroll.backend.createSystemConsoleAppender
import dev.karmakrafts.skroll.backend.createSystemLogAppender

/**
 * Adds a new console appender to this logger config.
 *
 * @param pattern The formatting pattern to apply to all messages passed to the new appender.
 * @param formatter The formatter used to apply the specified pattern to each message. See [Formatter].
 * @param filter The filter to apply for every message to determine whether it should be logged.
 * @param name The name of the appender.
 */
fun ConfigBuilder.consoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter = Formatter.default,
    filter: Filter = Filter.always,
    name: String? = null
) { // @formatter:on
    appender(ConsoleAppender(pattern, formatter, filter, name))
}

/**
 * Adds a new system log appender to this logger config.
 * This will use the default log appender for the underlying platform.
 *
 * @param pattern The formatting pattern to apply to all messages passed to the new appender.
 * @param formatter The formatter used to apply the specified pattern to each message. See [Formatter].
 * @param filter The filter to apply for every message to determine whether it should be logged.
 * @param name The name of the appender.
 */
fun ConfigBuilder.systemLogAppender( // @formatter:off
    pattern: String,
    formatter: Formatter = Formatter.default,
    filter: Filter = Filter.always,
    name: String? = null
) { // @formatter:on
    appender(createSystemLogAppender(pattern, formatter, filter, name))
}

/**
 * Adds a new system console appender to this logger config.
 * This will use the default console appender for the underlying platform.
 *
 * @param pattern The formatting pattern to apply to all messages passed to the new appender.
 * @param formatter The formatter used to apply the specified pattern to each message. See [Formatter].
 * @param filter The filter to apply for every message to determine whether it should be logged.
 * @param name The name of the appender.
 */
fun ConfigBuilder.systemConsoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter = Formatter.default,
    filter: Filter = Filter.always,
    name: String? = null
) { // @formatter:on
    appender(createSystemConsoleAppender(pattern, formatter, filter, name))
}