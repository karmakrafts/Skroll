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
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Filters by comparing the log [Level] against a reference value.
 *
 * @property condition comparison to apply between the current level and [value]
 * @property value the reference log level
 */
@SerialName("level")
@Serializable
data class LevelCondition( // @formatter:off
    val condition: RefOrValue<Type>,
    val value: RefOrValue<Level>,
    override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableCondition() { // @formatter:on
    enum class Type {
        EQUALS,
        NOT_EQUALS,
        BELOW,
        ABOVE
    }

    override operator fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean {
        val value = this.value.resolve()
        return when (condition.resolve()) {
            Type.EQUALS -> value == level
            Type.NOT_EQUALS -> value != level
            Type.BELOW -> level < value
            Type.ABOVE -> level > value
        }
    }
}