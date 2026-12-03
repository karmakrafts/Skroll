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

import dev.karmakrafts.skroll.config.SerializableFilter
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * JSON `file` description for a fixed-path file sink on supported non-web targets.
 *
 * @param pattern inherited message-format pattern setting.
 * @param formatter registered formatter name used during runtime conversion.
 * @property path reference or literal specifying the target file path.
 * @param filter inherited entry filter, accepting all entries by default.
 * @param name inherited optional runtime appender identifier.
 */
@Serializable
@SerialName("file")
data class FileAppender(
    override val pattern: RefOrValue<String>,
    override val formatter: RefOrValue<String>,
    val path: RefOrValue<String>,
    override val filter: RefOrValue<SerializableFilter> = Value(SerializableFilter()),
    override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableAppender()