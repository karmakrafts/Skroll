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
import dev.karmakrafts.skroll.appender.RollingFileAppender as RollingFileAppenderImpl

@SerialName("rolling_file")
@Serializable
data class RollingFileAppender(
    override val pattern: RefOrValue<String>,
    override val formatter: RefOrValue<String>,
    @SerialName("base_path") val basePath: RefOrValue<String>,
    override val filter: RefOrValue<SerializableFilter> = Value(SerializableFilter()),
    override val name: RefOrValue<String?> = Value(null),
    @SerialName("file_count") val fileCount: RefOrValue<Int> = Value(RollingFileAppenderImpl.DEFAULT_FILE_COUNT),
    @SerialName("max_file_size") val maxFileSize: RefOrValue<Long> = Value(RollingFileAppenderImpl.DEFAULT_FILE_SIZE),
    @SerialName("use_timestamps") val useTimestamps: RefOrValue<Boolean> = Value(true),
    @SerialName("delete_existing") val deleteExisting: RefOrValue<Boolean> = Value(false),
    @SerialName("latest_suffix") val latestSuffix: RefOrValue<String> = Value(RollingFileAppenderImpl.DEFAULT_LATEST_SUFFIX)
) : AbstractSerializableAppender()