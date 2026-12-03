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

@file:OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)

package dev.karmakrafts.skroll.backend

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.backend.ConsoleColorScheme
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.appender.SynchronizedConsoleAppender
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKStringFromUtf8
import platform.posix.getenv
import kotlin.experimental.ExperimentalNativeApi

internal actual fun getConsoleColorScheme(): ConsoleColorScheme = ConsoleColorScheme.DARK

internal actual fun getOverrideLogLevel(): Level? { // @formatter:off
    return getenv("LOGNITY_DEFAULT_LEVEL")?.toKStringFromUtf8()?.let(Level::byName)
} // @formatter:on

internal actual fun getDefaultLogLevel(): Level {
    return getOverrideLogLevel() ?: if (Platform.isDebugBinary) Level.DEBUG else Level.INFO
}

internal actual fun createSystemConsoleAppender( // @formatter:off
    pattern: String,
    formatter: Formatter,
    filter: Filter,
    name: String?
): Appender = SynchronizedConsoleAppender(pattern, formatter, filter, name) // @formatter:on
