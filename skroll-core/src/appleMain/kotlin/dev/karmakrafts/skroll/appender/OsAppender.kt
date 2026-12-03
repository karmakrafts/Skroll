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

import dev.karmakrafts.skroll.api.ansi.toAnsi
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.util.osLogType
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ptr
import platform.darwin.__dso_handle
import platform.darwin._os_log_internal
import platform.darwin.os_log_create
import platform.darwin.os_log_t

/**
 * Writes accepted messages to Apple's unified logging system with public string visibility.
 *
 * Delegates are cached per logger across appender instances. The logger context's
 * name, or its string representation when unnamed, supplies the subsystem; the
 * category is always `general`. ANSI sequences are stripped and severity is mapped
 * through [osLogType]. The marker is passed to the filter but does not choose a delegate.
 *
 * @param pattern Template consumed by [formatter] before appending.
 * @param formatter Formatter selected for unified-log output.
 * @param filter Predicate checked before writing each message.
 * @param name Optional appender identifier, independent of the subsystem and category.
 */
class OsAppender( // @formatter:off
    override val pattern: String,
    override val formatter: Formatter,
    override val filter: Filter,
    override val name: String? = null
) : AbstractAppender() { // @formatter:on
    /** Holds the shared per-logger delegate cache and fixed `general` category. */
    companion object {
        private const val CATEGORY: String = "general"
        private val delegates: HashMap<Logger, os_log_t> = HashMap()
        private val delegatesLock: ReentrantLock = ReentrantLock()
    }

    private fun getOrCreateDelegate(logger: Logger): os_log_t = delegatesLock.withLock {
        delegates.getOrPut(logger) {
            val name = logger.context[Name]?.name ?: logger.toString()
            os_log_create(name, CATEGORY)
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
        if (!filter(logger, level, message, marker)) return
        _os_log_internal(
            __dso_handle.ptr,
            getOrCreateDelegate(logger),
            level.osLogType, "%{public}s", message.toAnsi().cleanString(),
        )
    }
}
