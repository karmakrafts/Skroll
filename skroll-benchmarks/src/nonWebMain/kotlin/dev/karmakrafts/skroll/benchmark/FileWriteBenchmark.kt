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

import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import kotlinx.benchmark.TearDown
import kotlinx.io.Sink
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString

/** Provides a buffered file-write baseline without Skroll formatting or logger dispatch. */
@State(Scope.Benchmark)
open class FileWriteBenchmark {
    private val path: Path = Path("file_benchmark.txt")
    private val sink: Sink = SystemFileSystem.sink(path).buffered()

    /** Writes one fixed line to the buffered sink without explicitly flushing it. */
    @Benchmark
    fun run() {
        sink.writeString("001100 010010 011110 100001 101101 110011\n")
    }

    /** Closes the sink and deletes the benchmark output file if it exists. */
    @TearDown
    fun tearDown() {
        sink.close()
        SystemFileSystem.delete(path, mustExist = false)
    }
}