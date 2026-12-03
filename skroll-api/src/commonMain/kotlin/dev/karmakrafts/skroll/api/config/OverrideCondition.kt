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

package dev.karmakrafts.skroll.api.config

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker

/**
 * Functional interface for defining conditions for log config overrides.
 */
fun interface OverrideCondition {
    companion object {
        /**
         * A condition that is never met.
         */
        val never: OverrideCondition = { _, _, _ -> false }
    }

    /**
     * Determines whether the condition is met for the given [logger] and [marker].
     *
     * @param logger the logger to check.
     * @param level The level of the message being logged.
     * @param marker the marker to check.
     * @return true if the condition is met, false otherwise.
     */
    operator fun invoke(logger: Logger, level: Level, marker: Marker?): Boolean
}