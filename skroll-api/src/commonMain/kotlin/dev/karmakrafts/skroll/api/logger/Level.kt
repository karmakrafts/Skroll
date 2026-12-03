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

package dev.karmakrafts.skroll.api.logger

import dev.karmakrafts.skroll.api.backend.Backend

/**
 * Message severities in ascending declaration order, from detailed tracing to fatal failures.
 *
 * @property symbol Emoji associated with the severity for use by formatters.
 */
enum class Level( // @formatter:off
    val symbol: String
) { // @formatter:on
    // @formatter:off
    /** Fine-grained diagnostic tracing; the lowest declared severity. */
    TRACE("\uD83D\uDD0E"),
    /** Diagnostic information intended for debugging. */
    DEBUG("\uD83E\uDEB2"),
    /** Informational events describing normal operation. */
    INFO ("\uD83D\uDCDC"),
    /** Warnings about potentially problematic conditions. */
    WARN ("\u26A0\uFE0F"),
    /** Errors indicating a failed operation or other failure. */
    ERROR("\uD83D\uDD25"),
    /** Critical failures; the highest declared severity. Logging at this level does not itself terminate execution. */
    FATAL("\uD83D\uDC80");
    // @formatter:on

    /** Backend default severity and case-insensitive lookup of declared level names. */
    companion object {
        /** Reads the selected [Backend.defaultLevel] each time it is accessed. */
        inline val default: Level get() = Backend.defaultLevel

        /**
         * Finds a level whose declared name equals [name], ignoring case; returns `null` for unknown or untrimmed
         * names.
         */
        fun byName(name: String): Level? = entries.find { level -> level.name.equals(name, true) }
    }
}
