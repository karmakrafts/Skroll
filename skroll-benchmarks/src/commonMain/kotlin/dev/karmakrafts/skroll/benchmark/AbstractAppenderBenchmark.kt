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

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.NoopLogger
import kotlinx.benchmark.Benchmark

abstract class AbstractAppenderBenchmark<A : Appender> {
    protected abstract val appender: A

    protected val dummyLogger: Logger = object : Logger by NoopLogger {
        override var isEnabled: Boolean = true
        override var level: Level = Level.TRACE
    }

    @Benchmark
    fun run() {
        appender.append(dummyLogger, Level.INFO, "001100 010010 011110 100001 101101 110011", null)
    }
}