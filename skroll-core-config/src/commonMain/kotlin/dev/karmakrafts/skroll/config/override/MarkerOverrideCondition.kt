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

package dev.karmakrafts.skroll.config.override

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.condition.MarkerConditionType
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * JSON `marker` logger override predicate comparing marker key or display name, not enablement.
 * Missing markers follow [MarkerConditionType]'s null rules. Settings resolve on each invocation.
 *
 * @property condition marker field and comparison operation.
 * @property value case-sensitive operand for the selected field.
 */
@SerialName("marker")
@Serializable
data class MarkerOverrideCondition( // @formatter:off
    val condition: RefOrValue<MarkerConditionType>,
    val value: RefOrValue<String>
) : AbstractSerializableOverrideCondition() { // @formatter:on
    override operator fun invoke(logger: Logger, level: Level, marker: Marker?): Boolean {
        val value = this.value.resolve()
        return condition.resolve()(marker?.key, marker?.name, value)
    }
}