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
 * Reports nonempty, accepted messages as individual Windows Event Log events.
 *
 * Event-source handles are cached per logger in this appender, using the logger
 * context's name or its string representation. Each event receives a random UUID's
 * hash as its ID and a type from [eventType]. Messages are sent unchanged, including
 * any ANSI sequences. Handles are deregistered by a backend shutdown hook.
 *
 * @param pattern Template consumed by [formatter] before appending.
 * @param formatter Formatter selected for Event Log output.
 * @param filter Predicate checked for each nonempty message before reporting it.
 * @param name Optional appender identifier, independent of the event source.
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
