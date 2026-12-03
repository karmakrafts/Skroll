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

package dev.karmakrafts.skroll.config.appender

import dev.karmakrafts.skroll.config.SerializableConfig
import dev.karmakrafts.skroll.config.SerializableFilter
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import kotlinx.serialization.Transient

/**
 * Serializable description of an appender used by Lognity.
 *
 * This is the polymorphic base type for all appender definitions that can
 * appear in the JSON configuration.
 */
interface SerializableAppender {
    @Transient
    var config: SerializableConfig

    /**
     * The log pattern to use for this appender.
     */
    val pattern: RefOrValue<String>

    /**
     * The name of the formatter to use for this appender.
     */
    val formatter: RefOrValue<String>

    /**
     * The filter to apply to this appender.
     */
    val filter: RefOrValue<SerializableFilter>

    /**
     * Optional name for this appender.
     */
    val name: RefOrValue<String?>
}