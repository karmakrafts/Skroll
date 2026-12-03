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
 * Creates and registers a [FileAppender], opening [path] immediately.
 *
 * Accepted messages are queued with ANSI sequences removed and a newline appended.
 * Existing content is preserved unless [deleteExisting] is set.
 *
 * @receiver Configuration builder receiving the file destination.
 * @param path Output filename, resolved by the system filesystem; its parent must exist.
 * @param pattern Template interpreted by [formatter] for this destination.
 * @param formatter Event renderer; defaults to the facade's selected formatter.
 * @param filter Predicate checked before enqueueing; accepts every message by default.
 * @param name Optional appender identifier.
 * @param deleteExisting Whether to delete the output file before opening it.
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
 * Creates and registers a [RollingFileAppender], initializing its file ring immediately.
 *
 * Rotation follows whole-message writes, so a file can exceed [maxFileSize]. See
 * [RollingFileAppender] for restoration, naming, and queue-flush behavior.
 *
 * @receiver Configuration builder receiving the rolling destination.
 * @param basePath Directory and base filename used to derive indexed segment paths.
 * @param pattern Template interpreted by [formatter] for this destination.
 * @param formatter Event renderer; defaults to the facade's selected formatter.
 * @param filter Predicate checked before enqueueing; accepts every message by default.
 * @param name Optional appender identifier.
 * @param maxFileCount Positive ring capacity, including the active file; defaults to eight.
 * @param maxFileSize Newly written UTF-8 byte threshold for rotation; defaults to 10 MiB.
 * @param useTimestamps Whether to add UTC creation timestamps to segment filenames.
 * @param deleteExisting Whether to remove matching segment files during initialization.
 * @param latestSuffix Active-file suffix before the extension; empty disables it.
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
