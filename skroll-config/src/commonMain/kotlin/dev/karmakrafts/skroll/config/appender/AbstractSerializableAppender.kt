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
import kotlinx.serialization.Transient

/** Stores appender ownership and propagates each assigned configuration to the resolved filter. */
abstract class AbstractSerializableAppender : SerializableAppender {
    @Transient
    private lateinit var _config: SerializableConfig
    override var config: SerializableConfig
        get() = _config
        set(value) {
            filter.resolveTemplate(value).config = value // Propagate to filter instances
            _config = value
        }
}