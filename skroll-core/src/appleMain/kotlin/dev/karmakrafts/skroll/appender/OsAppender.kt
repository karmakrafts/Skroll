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
 * Appender that writes log messages to the Apple unified logging system (os_log).
 *
 * It creates a separate `os_log_t` for each [Logger] using the logger's name as the category.
 * Lognity's [Level] is mapped to the corresponding `os_log_type_t`.
 *
 * @property pattern The formatting pattern string used by this appender.
 * @property formatter The formatter that produces the final message from [pattern].
 * @property filter A filter that decides whether a given message should be written.
 * @property name Optional name for this appender.
 */
class OsAppender( // @formatter:off
    override val pattern: String,
    override val formatter: Formatter,
    override val filter: Filter,
    override val name: String? = null
) : AbstractAppender() { // @formatter:on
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
