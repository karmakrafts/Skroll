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

package dev.karmakrafts.skroll.config.condition

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.SerializableConfig
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import kotlinx.serialization.Transient

/**
 * Polymorphic predicate used by serializable filters and composite conditions to accept log entries.
 */
interface SerializableCondition {
    /** Owning configuration for template resolution; must be assigned before dependent evaluation. */
    @Transient
    var config: SerializableConfig

    /**
     * Optional identifier used by the built-in `conditions` template provider.
     */
    val name: RefOrValue<String?>

    /**
     * Tests a log entry without writing it.
     *
     * @param logger logger producing the entry.
     * @param level severity of the entry.
     * @param message text to test.
     * @param marker attached marker, if any.
     * @return whether the entry satisfies this predicate.
     */
    operator fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean
}