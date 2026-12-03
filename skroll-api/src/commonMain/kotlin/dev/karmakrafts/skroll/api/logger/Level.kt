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
 * The log level designates the importance of a logged message in
 * ascending order.
 */
enum class Level( // @formatter:off
    val symbol: String
) { // @formatter:on
    // @formatter:off
    TRACE("\uD83D\uDD0E"),
    DEBUG("\uD83E\uDEB2"),
    INFO ("\uD83D\uDCDC"),
    WARN ("\u26A0\uFE0F"),
    ERROR("\uD83D\uDD25"),
    FATAL("\uD83D\uDC80");
    // @formatter:on

    companion object {
        /**
         * Retrieves the default log level as determined by the application.
         */
        inline val default: Level get() = Backend.defaultLevel

        fun byName(name: String): Level? = entries.find { level -> level.name.equals(name, true) }
    }
}
