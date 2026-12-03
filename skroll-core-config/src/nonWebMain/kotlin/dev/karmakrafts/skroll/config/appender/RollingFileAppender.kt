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

/**
 * JSON `rolling_file` description carrying rotation settings for the core rolling-file sink.
 * Defaults for retention count, size, and the latest-file suffix come from the runtime appender.
 *
 * @param pattern inherited message-format pattern setting.
 * @param formatter registered formatter name used during runtime conversion.
 * @property basePath reference or literal defining the base path for generated log files.
 * @param filter inherited entry filter, accepting all entries by default.
 * @param name inherited optional runtime appender identifier.
 * @property fileCount configured file-retention count, serialized as `file_count`.
 * @property maxFileSize configured rotation size in bytes, serialized as `max_file_size`.
 * @property useTimestamps whether generated file names include timestamps; defaults to true.
 * @property deleteExisting whether existing log files should be deleted; defaults to false.
 * @property latestSuffix suffix identifying the current log file, serialized as `latest_suffix`.
 */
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