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

@file:JvmName("ConfigBuilderExtensions$")

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.config.ConfigBuilder
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.appender.FileAppender
import dev.karmakrafts.skroll.appender.RollingFileAppender
import kotlinx.io.files.Path
import kotlin.jvm.JvmName

/**
 * Adds a new file appender to this logger config.
 *
 * @param pattern The formatting pattern to apply to all messages passed to the new appender.
 * @param path The file path at which to save the log.
 * @param formatter The formatter used to apply the specified pattern to each message. See [Formatter].
 * @param filter The filter to apply for every message to determine whether it should be logged.
 * @param name The name of the appender.
 * @param deleteExisting Whether to delete the existing log file at [path] on startup.
 */
fun ConfigBuilder.fileAppender( // @formatter:off
    path: String,
    pattern: String,
    formatter: Formatter = Formatter.default,
    filter: Filter = Filter.always,
    name: String? = null,
    deleteExisting: Boolean = false
) { // @formatter:on
    appender(FileAppender(pattern, formatter, filter, Path(path), name, deleteExisting))
}

/**
 * Adds a new rolling file appender to this logger config.
 *
 * @param pattern The formatting pattern to apply to all messages passed to the new appender.
 * @param basePath The base file path at which to save the logs.
 * @param formatter The formatter used to apply the specified pattern to each message. See [Formatter].
 * @param filter The filter to apply for every message to determine whether it should be logged.
 * @param name The name of the appender.
 * @param maxFileCount The maximum number of log files to keep.
 * @param maxFileSize The maximum size in bytes for a single log file before it is rolled.
 * @param useTimestamps Whether to include timestamps in the rolled file names.
 * @param deleteExisting Whether to delete existing log files matching the pattern on startup.
 * @param latestSuffix The suffix used for the current active log file.
 */
fun ConfigBuilder.rollingFileAppender( // @formatter:off
    basePath: String,
    pattern: String,
    formatter: Formatter = Formatter.default,
    filter: Filter = Filter.always,
    name: String? = null,
    maxFileCount: Int = RollingFileAppender.DEFAULT_FILE_COUNT,
    maxFileSize: Long = RollingFileAppender.DEFAULT_FILE_SIZE,
    useTimestamps: Boolean = true,
    deleteExisting: Boolean = false,
    latestSuffix: String = RollingFileAppender.DEFAULT_LATEST_SUFFIX
) { // @formatter:on
    appender(
        RollingFileAppender(
            pattern,
            formatter,
            filter,
            Path(basePath),
            name,
            maxFileCount,
            maxFileSize,
            useTimestamps,
            deleteExisting,
            latestSuffix,
        ),
    )
}
