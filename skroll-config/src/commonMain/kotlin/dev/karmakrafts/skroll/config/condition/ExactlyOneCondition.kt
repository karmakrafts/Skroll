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
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Built-in `exactly_one` predicate accepting an entry only when one child matches.
 * Every child is evaluated, and an empty list rejects every entry. Assigning a configuration
 * propagates it only to resolved children derived from [AbstractSerializableCondition].
 *
 * @property conditions child references resolved against the owning configuration in list order.
 * @param name optional inherited condition name for template lookup.
 */
@SerialName("exactly_one")
@Serializable
data class ExactlyOneCondition(
    val conditions: List<RefOrValue<SerializableCondition>>, override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableCondition() {
    override var config: SerializableConfig
        get() = _config
        set(value) {
            _config = value
            conditions.map { it.resolveTemplate(value) }
                .filterIsInstance<AbstractSerializableCondition>()
                .forEach { it.config = value }
        }

    override fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean { // @formatter:off
        return conditions.map { refOrValue -> refOrValue.resolveTemplate(config) }
            .count { condition -> condition(logger, level, message, marker) } == 1
    } // @formatter:on
}