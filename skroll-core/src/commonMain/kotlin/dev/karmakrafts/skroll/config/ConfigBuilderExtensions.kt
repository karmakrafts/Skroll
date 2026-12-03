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
 * Registers a [ConsoleAppender] that prints accepted messages to standard output.
 * Unlike [systemConsoleAppender], this always selects the common console implementation.
 *
 * @receiver Configuration builder receiving the newly created appender.
 * @param pattern Template interpreted by [formatter] for this destination.
 * @param formatter Event renderer; defaults to the facade's selected formatter.
 * @param filter Predicate checked before printing; accepts every message by default.
 * @param name Optional appender identifier.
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
 * Registers the platform's system-log destination.
 *
 * Android uses Logcat, Apple uses unified logging, and Windows Native uses the
 * Event Log. JVM and web use their extended consoles; Linux and WASI use standard output.
 *
 * @receiver Configuration builder receiving the platform-selected appender.
 * @param pattern Template interpreted by [formatter] for this destination.
 * @param formatter Event renderer; defaults to the facade's selected formatter.
 * @param filter Predicate checked before output; accepts every message by default.
 * @param name Optional appender identifier.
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
 * Registers the platform's console implementation rather than its native system log.
 *
 * JVM routes error levels to standard error, web selects JavaScript console methods,
 * and Native synchronizes console writes. Android JVM and WASI use standard output.
 *
 * @receiver Configuration builder receiving the platform-selected console appender.
 * @param pattern Template interpreted by [formatter] for this destination.
 * @param formatter Event renderer; defaults to the facade's selected formatter.
 * @param filter Predicate checked before output; accepts every message by default.
 * @param name Optional appender identifier.
 */
fun ConfigBuilder.systemConsoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter = Formatter.default,
    filter: Filter = Filter.always,
    name: String? = null
) { // @formatter:on
    appender(createSystemConsoleAppender(pattern, formatter, filter, name))
}