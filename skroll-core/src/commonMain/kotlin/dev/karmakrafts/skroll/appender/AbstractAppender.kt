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
import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.format.CompiledFormat
import dev.karmakrafts.skroll.format.FormatterContext
import dev.karmakrafts.skroll.io.ioDispatcher
import kotlinx.coroutines.withContext
import kotlin.concurrent.atomics.AtomicReference

/**
 * Base appender whose suspending append and flush operations dispatch their
 * synchronous counterparts to the platform I/O dispatcher.
 *
 * [dev.karmakrafts.skroll.format.SimpleFormatter] also uses each instance to cache
 * its compiled pattern. Subclasses supply the synchronous output behavior.
 */
abstract class AbstractAppender : Appender {
    internal val cachedFormat: AtomicReference<CompiledFormat<FormatterContext>?> = AtomicReference(null)

    @ExperimentalLoggingApi
    override suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?) {
        withContext(ioDispatcher) {
            append(logger, level, message, marker)
        }
    }

    @ExperimentalLoggingApi
    override suspend fun flushSuspend() {
        withContext(ioDispatcher) {
            flush()
        }
    }
}