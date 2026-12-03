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
 * JSON `level` filter comparing the entry level rather than the logger's configured threshold.
 * The comparison and operand resolve directly on every invocation.
 *
 * @property condition equality or strict ordering operation.
 * @property value reference level to compare the entry against.
 * @param name optional inherited identifier for condition-template lookup.
 */
@SerialName("level")
@Serializable
data class LevelCondition( // @formatter:off
    val condition: RefOrValue<Type>,
    val value: RefOrValue<Level>,
    override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableCondition() { // @formatter:on
    /** Comparisons between an entry's level and the configured reference level. */
    enum class Type {
        /** Accepts only the reference level. */
        EQUALS,
        /** Accepts every level other than the reference level. */
        NOT_EQUALS,
        /** Accepts levels strictly below the reference in [Level] ordering. */
        BELOW,
        /** Accepts levels strictly above the reference in [Level] ordering. */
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