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

@file:OptIn(ExperimentalWasmJsInterop::class)

package dev.karmakrafts.skroll.backend

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.backend.ConsoleColorScheme
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.appender.ExtendedConsoleAppender
import dev.karmakrafts.skroll.util.getProcess
import dev.karmakrafts.skroll.util.isDarkColorScheme
import dev.karmakrafts.skroll.util.isNode
import js.string.JsStrings.toKotlinString
import web.url.URLSearchParams
import web.window.window

internal actual fun getConsoleColorScheme(): ConsoleColorScheme =
    if (isDarkColorScheme) ConsoleColorScheme.DARK else ConsoleColorScheme.LIGHT

internal actual fun getOverrideLogLevel(): Level? {
    if (isNode) {
        val levelName = getProcess().env.LOGNITY_DEFAULT_LEVEL ?: return null
        return Level.entries.find { it.name.equals(levelName, true) }
    }
    val params = URLSearchParams(window.location.search)
    val levelName = params.get("logLevel".toJsString())?.toKotlinString()
    return Level.entries.find { it.name.equals(levelName, true) }
}

internal actual fun getDefaultLogLevel(): Level = getOverrideLogLevel() ?: Level.INFO

internal actual fun createSystemLogAppender( // @formatter:off
    pattern: String,
    formatter: Formatter,
    filter: Filter,
    name: String?
): Appender = ExtendedConsoleAppender(pattern, formatter, filter, name) // @formatter:on

internal actual fun createSystemConsoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter,
    filter: Filter,
    name: String?
): Appender = ExtendedConsoleAppender(pattern, formatter, filter, name) // @formatter:on
