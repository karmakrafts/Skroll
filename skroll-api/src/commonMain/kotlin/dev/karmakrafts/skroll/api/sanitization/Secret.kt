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

package dev.karmakrafts.skroll.api.sanitization

import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageScope

/**
 * Converts the given value into a string using [Any.toString]
 * and sanitizes the result, based on the [Logger] configuration.
 *
 * If [dev.karmakrafts.skroll.api.config.Config.sanitizationMode] is [SanitizationMode.DISABLED],
 * the value is taken as is and left unmodified.
 * When it is [SanitizationMode.OBFUSCATE] (which is the global default),
 * the value is converted into an obfuscated placeholder of the same length made of '*' asterisks.
 * If the mode is [SanitizationMode.HIDE], the value is omitted completely from the log output,
 * for information where even revealing the length is considered too sensitive.
 *
 * @param value The value to sanitize on demand if needed.
 * @return A sanitized version of the passed in value, depending
 *  on the current [Logger.config].
 */
context(logger: Logger, _: MessageScope)
fun secret(value: Any?): String {
    val rawString = value.toString()
    return when (logger.config.sanitizationMode) {
        SanitizationMode.OBFUSCATE -> "*".repeat(rawString.length)
        SanitizationMode.OBFUSCATE_FIXED -> "***"
        SanitizationMode.HIDE -> ""
        else -> rawString
    }
}