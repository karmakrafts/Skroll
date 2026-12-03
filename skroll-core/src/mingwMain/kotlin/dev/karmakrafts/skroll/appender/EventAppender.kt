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

import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.util.eventType
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.cValuesOf
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.wcstr
import platform.windows.DeregisterEventSource
import platform.windows.HANDLE
import platform.windows.RegisterEventSourceW
import platform.windows.ReportEventW
import kotlin.uuid.Uuid

/**
 * Appender that writes log messages to the Windows Event Log.
 *
 * It maps Lognity's [Level] to Windows event types and uses the [Logger] name as the event source.
 * Each log message is reported as a separate event in the Windows Event Log.
 *
 * @property pattern The formatting pattern string used by this appender.
 * @property formatter The formatter that produces the final message from [pattern].
 * @property filter A filter that decides whether a given message should be written.
 * @property name Optional name for this appender.
 */
@OptIn(ExperimentalForeignApi::class)
class EventAppender( // @formatter:off
    override val pattern: String,
    override val formatter: Formatter,
    override val filter: Filter,
    override val name: String? = null
) : AbstractAppender() { // @formatter:on
    private val eventSources: HashMap<Logger, HANDLE> = HashMap()
    private val eventSourcesLock: ReentrantLock = ReentrantLock()

    init {
        Backend.addShutdownHook(::dispose)
    }

    private fun getOrCreateEventSource(logger: Logger): HANDLE {
        return eventSourcesLock.withLock {
            eventSources.getOrPut(logger) {
                val name = logger.context[Name]?.name ?: logger.toString()
                requireNotNull(RegisterEventSourceW(null, name)) {
                    "Could not create event source for logger $logger"
                }
            }
        }
    }

    override fun append(logger: Logger, level: Level, message: String, marker: Marker?) = memScoped {
        if (message.isEmpty() || !filter(logger, level, message, marker)) return@memScoped
        val eventSource = getOrCreateEventSource(logger)
        val eventId = Uuid.random().hashCode().toUInt()
        ReportEventW(eventSource, level.eventType, 0U, eventId, null, 1U, 0U, cValuesOf(message.wcstr.ptr), null)
    }

    private fun dispose() {
        eventSourcesLock.withLock {
            for ([_, handle] in eventSources) {
                DeregisterEventSource(handle)
            }
        }
    }
}
