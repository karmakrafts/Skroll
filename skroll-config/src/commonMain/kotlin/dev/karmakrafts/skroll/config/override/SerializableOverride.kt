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
import dev.karmakrafts.skroll.config.SerializableConfig
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * Conditional logger settings converted into a runtime override by [SerializableConfig].
 *
 * @property condition predicate selecting loggers to which the settings apply.
 * @property level resolved replacement level, or null to leave the level unchanged.
 * @property enableState resolved replacement enablement, serialized as `enabled`; null leaves it unchanged.
 */
@Serializable
data class SerializableOverride(
    val condition: SerializableOverrideCondition,
    val level: RefOrValue<Level>? = null,
    @SerialName("enabled") val enableState: RefOrValue<Boolean>? = null
) {
    @Transient
    private lateinit var _config: SerializableConfig

    /**
     * Owning configuration, also assigned to [condition] whenever this property is set.
     * Reading it before assignment fails.
     */
    var config: SerializableConfig
        get() = _config
        set(value) {
            condition.config = value
            _config = value
        }
}