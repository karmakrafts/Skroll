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

package dev.karmakrafts.skroll.api.appender

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker

/**
 * A no-operation implementation of [Appender] that silently discards all log output.
 *
 * This is useful when you want to disable logging entirely (for tests, benchmarks,
 * or embedded environments) or as a placeholder when no real output target is desired.
 *
 * Behavior summary:
 * - [formatter] is set to [Formatter.identity], i.e., it does not transform messages.
 * - [pattern] is an empty string because no formatting/output is performed.
 * - [append] performs no action and immediately returns.
 */
object NoopAppender : Appender {
    override val name: String = "noop"
    override val formatter: Formatter = Formatter.identity
    override val pattern: String = ""

    override fun append(logger: Logger, level: Level, message: String, marker: Marker?) = Unit

    @ExperimentalLoggingApi
    override suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?) = Unit
}