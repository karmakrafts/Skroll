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
 * Renders [value] according to the contextual logger's configured sanitization mode.
 *
 * The value is always converted to a string first, even in fixed-obfuscation and hide modes;
 * `null` becomes `null` text before sanitization. Length-preserving obfuscation counts string
 * code units, fixed obfuscation returns `***`, hiding returns an empty string, and disabled
 * sanitization returns the raw text. Only values explicitly passed here are protected.
 *
 * @param value Value to stringify and sanitize within a message provider.
 * @return The sanitized text selected by the logger's configuration.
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