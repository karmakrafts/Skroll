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
import dev.karmakrafts.skroll.api.logger.Logger.CoroutineName
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.condition.StringConditionType
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * JSON `coroutine_name` logger override predicate comparing the context's coroutine name.
 * A missing name is null, so negated string comparisons match it. Settings resolve on each invocation.
 *
 * @property condition case-sensitive string comparison operation.
 * @property value operand compared with the context name.
 */
@SerialName("coroutine_name")
@Serializable
data class CoroutineNameOverrideCondition( // @formatter:off
    val condition: RefOrValue<StringConditionType>,
    val value: RefOrValue<String>
) : AbstractSerializableOverrideCondition() { // @formatter:on
    override fun invoke(logger: Logger, level: Level, marker: Marker?): Boolean {
        val name = logger.context[CoroutineName]?.name
        val value = this.value.resolve()
        return condition.resolve()(name, value)
    }
}