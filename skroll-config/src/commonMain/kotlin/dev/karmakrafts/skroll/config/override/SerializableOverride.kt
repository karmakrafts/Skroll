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
 * Serializable log configuration override.
 *
 * @property condition the condition that must be met for this override to be applied.
 * @property level the log level to use if the condition is met, or null to keep the original level.
 * @property enableState the enable state to use if the condition is met, or null to keep the original state.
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
     * The configuration this override belongs to.
     */
    var config: SerializableConfig
        get() = _config
        set(value) {
            condition.config = value
            _config = value
        }
}