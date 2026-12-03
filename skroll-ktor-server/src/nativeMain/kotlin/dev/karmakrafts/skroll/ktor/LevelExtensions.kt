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

package dev.karmakrafts.skroll.ktor

import dev.karmakrafts.skroll.api.logger.Level
import io.ktor.util.logging.LogLevel

/**
 * Convert a Lognity [Level] to a Ktor [LogLevel].
 *
 * Mapping:
 * - TRACE -> TRACE
 * - DEBUG -> DEBUG
 * - INFO -> INFO
 * - WARN -> WARN
 * - ERROR and FATAL -> ERROR (Ktor has no distinct FATAL level)
 */
fun Level.asKtorLevel(): LogLevel = when (this) {
    Level.TRACE -> LogLevel.TRACE
    Level.DEBUG -> LogLevel.DEBUG
    Level.INFO -> LogLevel.INFO
    Level.WARN -> LogLevel.WARN
    Level.ERROR, Level.FATAL -> LogLevel.ERROR
}