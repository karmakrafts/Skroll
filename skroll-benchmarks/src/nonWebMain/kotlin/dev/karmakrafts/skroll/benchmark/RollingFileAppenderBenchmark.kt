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

import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.appender.RollingFileAppender
import dev.karmakrafts.skroll.format.SimpleFormatter
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import kotlinx.benchmark.TearDown
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * Measures direct rolling-file appends in the `rolling_file_benchmark` directory.
 *
 * Uses suffix-based rotation without timestamps and permits deletion of existing log files.
 */
@State(Scope.Benchmark)
open class RollingFileAppenderBenchmark : AbstractAppenderBenchmark<RollingFileAppender>() {
    private val directory: Path = Path("rolling_file_benchmark")

    init {
        SystemFileSystem.createDirectories(directory)
    }

    override val appender: RollingFileAppender = RollingFileAppender(
        pattern = "[{{level}}] {{hh}}:{{mm}}:{{ss}}.{{SSS}} ({{name}} @ {{threadId}}) {{message}}{{r}}",
        filter = Filter.always,
        formatter = SimpleFormatter.default,
        basePath = Path(directory, "benchmark.txt"),
        useTimestamps = false,
        deleteExisting = true,
        latestSuffix = ".latest"
    )

    /** Deletes the files in the benchmark directory and then the directory itself. */
    @TearDown
    fun tearDown() {
        for (entry in SystemFileSystem.list(directory)) {
            SystemFileSystem.delete(entry, mustExist = false)
        }
        SystemFileSystem.delete(directory, mustExist = false)
    }
}