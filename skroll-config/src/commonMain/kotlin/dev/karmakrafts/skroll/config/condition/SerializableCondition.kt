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
 * Base type for all filter conditions used by [dev.karmakrafts.skroll.config.SerializableFilter].
 *
 * Implementations decide based on the log [Level], message text, and optional [Marker].
 */
interface SerializableCondition {
    @Transient
    var config: SerializableConfig

    /**
     * Optional name for this condition.
     */
    val name: RefOrValue<String?>

    /**
     * Evaluates the condition.
     *
     * @param logger The current [Logger] instance.
     * @param level The log level of the message being logged.
     * @param message the log message.
     * @param marker the log marker.
     * @return true if the condition is met, false otherwise.
     */
    operator fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean
}