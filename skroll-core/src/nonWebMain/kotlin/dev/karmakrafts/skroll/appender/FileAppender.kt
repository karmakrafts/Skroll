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
import dev.karmakrafts.skroll.io.AsyncSink
import dev.karmakrafts.skroll.util.ShutdownHandler
import kotlinx.io.files.Path

/**
 * Queues accepted messages for UTF-8 output to a single file, removing ANSI sequences
 * and adding one newline per message.
 *
 * The file is opened during construction and appended to unless [deleteExisting] is
 * set. A backend coroutine consumes the unbounded write queue; shutdown closes the
 * queue and waits for pending writes. Flushing only flushes the underlying buffer
 * and does not guarantee that all queued messages have been consumed.
 *
 * @param pattern Template consumed by [formatter] before appending.
 * @param formatter Formatter selected for this file destination.
 * @param filter Predicate checked before a message is enqueued.
 * @property path File opened for output; its parent directory must already exist.
 * @param name Optional appender identifier.
 * @param deleteExisting Whether to delete the existing file before opening it.
 */
class FileAppender( // @formatter:off
    override val pattern: String,
    override val formatter: Formatter,
    override val filter: Filter,
    val path: Path,
    override val name: String? = null,
    deleteExisting: Boolean = false
) : AbstractAppender() { // @formatter:on
    private val sink: AsyncSink = AsyncSink(path, deleteExisting)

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