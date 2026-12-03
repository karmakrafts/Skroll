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
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * JSON `logger_name` filter comparing the logger context's name, not its coroutine name or message.
 * An absent name is passed as null to [StringConditionType]; negated comparisons accept it.
 *
 * @property condition comparison resolved separately on each invocation.
 * @property value case-sensitive operand resolved on each invocation.
 * @param name optional inherited identifier for condition-template lookup.
 */
@Serializable
@SerialName("logger_name")
data class LoggerNameCondition( // @formatter:off
    val condition: RefOrValue<StringConditionType>,
    val value: RefOrValue<String>,
    override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableCondition() { // @formatter:on
    override fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean {
        val name = logger.context[Name]?.name
        val value = this.value.resolve()
        return condition.resolve()(name, value)
    }
}