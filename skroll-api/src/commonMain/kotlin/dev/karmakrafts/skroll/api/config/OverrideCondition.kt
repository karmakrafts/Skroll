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

/** Event predicate used to decide whether a configuration override applies, without inspecting message text. */
fun interface OverrideCondition {
    /** Default predicates for conditional configuration adjustments. */
    companion object {
        /** Rejects every event, preventing the associated override from applying. */
        val never: OverrideCondition = { _, _, _ -> false }
    }

    /**
     * Checks whether an override applies to this event.
     *
     * @param logger Logger processing the event.
     * @param level Severity of the event being considered.
     * @param marker Event marker, or `null` if unmarked.
     * @return `true` when the associated adjustments should apply.
     */
    operator fun invoke(logger: Logger, level: Level, marker: Marker?): Boolean
}