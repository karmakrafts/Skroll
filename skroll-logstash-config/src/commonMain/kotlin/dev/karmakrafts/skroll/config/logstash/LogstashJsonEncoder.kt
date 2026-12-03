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

package dev.karmakrafts.skroll.config.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.config.SerializableConfig
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import dev.karmakrafts.skroll.logstash.LogstashJsonEncoder as LogstashJsonEncoderImpl

/**
 * Serializable options for the runtime UTF-8 JSON event encoder.
 * Map containers and their values are resolved against the owning configuration before construction.
 *
 * @property customFields JSON fields merged over the encoder's standard event fields.
 * @property fieldNames Mapping from original names to output names; `[ignore]` removes a field after merging.
 * @property lineSeparator Text appended to each JSON object, normally a newline.
 */
@ExperimentalLoggingApi
@Serializable
data class LogstashJsonEncoder(
    @SerialName("custom_fields") val customFields: RefOrValue<Map<String, RefOrValue<JsonElement>>> = Value(
        emptyMap()
    ),
    @SerialName("field_names") val fieldNames: RefOrValue<Map<String, RefOrValue<String>>> = Value(emptyMap()),
    @SerialName("line_separator") val lineSeparator: RefOrValue<String> = Value("\n")
) {
    internal fun asEncoder(config: SerializableConfig): LogstashJsonEncoderImpl = LogstashJsonEncoderImpl(
        customFields = customFields.resolveTemplate(config).mapValues { (_, value) -> value.resolveTemplate(config) },
        fieldNames = fieldNames.resolveTemplate(config).mapValues { (_, value) -> value.resolveTemplate(config) },
        lineSeparator = lineSeparator.resolveTemplate(config)
    )
}