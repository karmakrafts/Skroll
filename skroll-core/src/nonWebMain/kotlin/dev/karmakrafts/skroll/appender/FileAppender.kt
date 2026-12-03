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
 * An appender that writes log messages to a file.
 *
 * @property pattern The pattern used for formatting log messages.
 * @property formatter The formatter used to format log events.
 * @property filter The filter used to decide whether to log a message.
 * @property path The path to the log file.
 * @property name The optional name of the appender.
 * @param deleteExisting If true, any existing file at the given path will be deleted upon initialization.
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