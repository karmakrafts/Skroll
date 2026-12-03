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
import dev.karmakrafts.skroll.api.logger.Logger.CoroutineName
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * JSON `coroutine_name` filter comparing the logger context's coroutine name, not message text.
 * Missing names are passed as null to [StringConditionType]. Both settings resolve on every invocation.
 *
 * @property condition case-sensitive string comparison operation.
 * @property value operand compared with the context name.
 * @param name optional inherited identifier for condition-template lookup.
 */
@Serializable
@SerialName("coroutine_name")
data class CoroutineNameCondition( // @formatter:off
    val condition: RefOrValue<StringConditionType>,
    val value: RefOrValue<String>,
    override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableCondition() { // @formatter:on
    override fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean {
        val name = logger.context[CoroutineName]?.name
        val value = this.value.resolve()
        return condition.resolve()(name, value)
    }
}