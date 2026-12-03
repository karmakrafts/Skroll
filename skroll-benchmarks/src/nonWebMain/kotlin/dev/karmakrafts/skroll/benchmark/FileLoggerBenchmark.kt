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

package dev.karmakrafts.skroll.benchmark

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.backend.DefaultBackend
import dev.karmakrafts.skroll.config.fileAppender
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import kotlinx.benchmark.TearDown
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * Measures logger dispatch to `file_logger_benchmark.log` through a configured file appender.
 *
 * Construction installs [DefaultBackend] and replaces the shared backend configuration.
 */
@State(Scope.Benchmark)
open class FileLoggerBenchmark : AbstractLoggerBenchmark<Logger>() {
    /** Holds the fixed output path shared by configuration and cleanup. */
    companion object {
        private const val PATH: String = "file_logger_benchmark.log"
    }

    init {
        Backend.set(DefaultBackend)
        Backend.configSpec = {
            fileAppender(
                path = PATH,
                pattern = "[{{level}}] {{hh}}:{{mm}}:{{ss}}.{{SSS}} ({{name}} @ {{threadId}}) {{message}}{{r}}"
            )
        }
    }

    override val logger: Logger = Logger("FileLoggerBenchmark")

    /** Deletes the logger's benchmark output file if it exists. */
    @TearDown
    fun tearDown() {
        SystemFileSystem.delete(Path(PATH), mustExist = false)
    }
}