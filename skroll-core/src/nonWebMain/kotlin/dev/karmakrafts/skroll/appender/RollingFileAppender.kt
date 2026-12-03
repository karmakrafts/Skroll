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

package dev.karmakrafts.skroll.appender

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.ansi.toAnsi
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.io.RollingAsyncSink
import dev.karmakrafts.skroll.util.ShutdownHandler
import kotlinx.io.files.Path

/**
 * Queues ANSI-cleaned, newline-terminated messages for UTF-8 output to a ring of files.
 *
 * Rotation happens after a complete message brings the bytes written since opening
 * or rotation to at least [maxFileSize]. Messages are not split, so this is a threshold,
 * not a strict file-size cap. Existing bytes in a resumed file are not counted.
 * Reusing a ring slot deletes its previous file; rotation opens the next file even
 * when no further message is queued.
 *
 * Construction creates parent directories and restores a matching active file when
 * possible. If none is found, matching files are removed and a new ring is started,
 * even when [deleteExisting] is false. Shutdown drains and closes the write queue;
 * flushing the buffer alone does not wait for that queue to drain.
 *
 * @param pattern Template consumed by [formatter] before appending.
 * @param formatter Formatter selected for this file destination.
 * @param filter Predicate checked before a message is enqueued.
 * @property basePath Directory and base filename from which indexed segment paths are derived.
 * @param name Optional appender identifier.
 * @param fileCount Number of ring slots, including the active file; must be positive.
 * @param maxFileSize Rotation threshold in newly written UTF-8 bytes, including newlines;
 *   use a positive value for size-based rotation.
 * @param useTimestamps Whether to insert a UTC creation timestamp after each slot index.
 * @param deleteExisting Whether to remove files matching this ring's naming pattern at construction.
 * @param latestSuffix Suffix before the extension identifying the active file, removed when
 *   it rolls; an empty string disables that distinction. Defaults to `-latest`.
 */
class RollingFileAppender(
    override val pattern: String,
    override val formatter: Formatter,
    override val filter: Filter,
    val basePath: Path,
    override val name: String? = null,
    fileCount: Int = DEFAULT_FILE_COUNT,
    maxFileSize: Long = DEFAULT_FILE_SIZE,
    useTimestamps: Boolean = true,
    deleteExisting: Boolean = false,
    latestSuffix: String = DEFAULT_LATEST_SUFFIX
) : AbstractAppender() {
    /** Default ring capacity, byte threshold, and active-file suffix. */
    companion object {
        /**
         * Default number of ring slots, including the active file: eight.
         */
        const val DEFAULT_FILE_COUNT: Int = 8

        /**
         * Default post-message rotation threshold: 10 MiB of newly written UTF-8 bytes.
         */
        const val DEFAULT_FILE_SIZE: Long = 1024 * 1024 * 10 // 10MB

        /**
         * Default active-file suffix, placed before the extension and removed on rotation.
         */
        const val DEFAULT_LATEST_SUFFIX: String = "-latest"
    }

    private val sink: RollingAsyncSink =
        RollingAsyncSink(basePath, fileCount, maxFileSize, useTimestamps, deleteExisting, latestSuffix)

    init {
        ShutdownHandler.register(sink::close, priority = 99)
    }

    override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
        if (!filter(logger, level, message, marker)) return
        sink.write("${message.toAnsi().cleanString()}\n")
    }

    @ExperimentalLoggingApi
    override suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?) {
        if (!filter(logger, level, message, marker)) return
        sink.writeSuspend("${message.toAnsi().cleanString()}\n")
    }

    override fun flush() = sink.flush()

    @ExperimentalLoggingApi
    override suspend fun flushSuspend() = sink.flushSuspend()
}