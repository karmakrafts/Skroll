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
 * JSON `marker` filter comparing an entry marker's key or display name, ignoring marker enablement.
 * A missing marker supplies null for both fields; [MarkerConditionType] defines the null behavior.
 *
 * @property condition field and comparison resolved on each invocation.
 * @property value case-sensitive operand resolved on each invocation.
 * @param name optional inherited identifier for condition-template lookup.
 */
@SerialName("marker")
@Serializable
data class MarkerCondition( // @formatter:off
    val condition: RefOrValue<MarkerConditionType>,
    val value: RefOrValue<String>,
    override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableCondition() { // @formatter:on
    override operator fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean {
        val value = this.value.resolve()
        return condition.resolve()(marker?.key, marker?.name, value)
    }
}