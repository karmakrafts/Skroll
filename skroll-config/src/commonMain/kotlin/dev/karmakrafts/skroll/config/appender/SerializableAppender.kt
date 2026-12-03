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
 * Polymorphic appender description interpreted by a registered [AppenderFactory].
 * Implementations expose resolvable settings rather than writing log entries themselves.
 */
interface SerializableAppender {
    /** Owning configuration used to resolve templates; assigned by [SerializableConfig]. */
    @Transient
    var config: SerializableConfig

    /**
     * Pattern string supplied to the runtime appender after reference resolution.
     */
    val pattern: RefOrValue<String>

    /**
     * Registered formatter factory name; an unknown name causes this appender to be skipped.
     */
    val formatter: RefOrValue<String>

    /**
     * Entry filter resolved against the owning configuration.
     */
    val filter: RefOrValue<SerializableFilter>

    /**
     * Runtime appender name, or a reference resolving to null for an unnamed appender.
     */
    val name: RefOrValue<String?>
}