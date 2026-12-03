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

package dev.karmakrafts.skroll.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi

@ExperimentalLoggingApi
enum class LogstashDropReason {
    NOT_STARTED,
    QUEUE_FULL,
    SHUTDOWN
}

/** Listener exceptions are isolated from logging. Callbacks can run on producers or the writer. */
@ExperimentalLoggingApi
interface LogstashListener {
    fun appenderStarted() = Unit
    fun appenderStopped() = Unit
    fun connectionOpened(destination: LogstashDestination) = Unit
    fun connectionClosed(destination: LogstashDestination) = Unit
    fun connectionFailed(destination: LogstashDestination, cause: Throwable) = Unit
    fun eventAppended(event: LogstashEvent) = Unit
    fun eventSent(event: LogstashEvent, byteCount: Int) = Unit
    fun eventDropped(event: LogstashEvent, reason: LogstashDropReason) = Unit
    fun eventFailed(event: LogstashEvent, cause: Throwable) = Unit
    fun writerFailed(cause: Throwable) = Unit
}