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

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.condition.AlwaysCondition
import dev.karmakrafts.skroll.config.condition.SerializableCondition
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * Appender filter accepting an entry only when every resolved condition matches.
 * Evaluation stops at the first rejection; an empty list accepts every entry.
 *
 * @property conditions predicates resolved against [config] in list order; defaults to [AlwaysCondition].
 */
@Serializable
data class SerializableFilter(
    val conditions: List<RefOrValue<SerializableCondition>> = listOf(Value(AlwaysCondition))
) : Filter {
    @Transient
    private lateinit var _config: SerializableConfig
    /** Owning configuration, propagated to all resolved conditions on assignment; unset until assigned. */
    var config: SerializableConfig
        get() = _config
        set(value) {
            for (condition in conditions) { // Propagate to conditions
                condition.resolveTemplate(value).config = value
            }
            _config = value
        }

    override operator fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean {
        return conditions.all { cond -> cond.resolveTemplate(config)(logger, level, message, marker) }
    }
}