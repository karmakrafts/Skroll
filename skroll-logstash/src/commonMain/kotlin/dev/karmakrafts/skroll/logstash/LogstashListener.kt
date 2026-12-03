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

/** Lifecycle or queue condition responsible for discarding an event. */
@ExperimentalLoggingApi
enum class LogstashDropReason {
    /** Append occurred before startup or after the appender ceased to be started. */
    NOT_STARTED,
    /** Queue admission failed, timed out, or an undelivered event was reported before shutdown. */
    QUEUE_FULL,
    /** Shutdown closed the queue or abandoned an accepted event. */
    SHUTDOWN
}

/**
 * Observes appender activity with optional callbacks whose exceptions are ignored by the appender.
 * Callbacks may run on producer threads or the writer and must be fast, thread-safe, and must not
 * synchronously flush or stop the appender. Sending bytes does not imply remote acknowledgement.
 */
@ExperimentalLoggingApi
interface LogstashListener {
    /** Called on the writer when a started appender begins processing. */
    fun appenderStarted() = Unit
    /** Called when the worker completes, including cancellation or failure. */
    fun appenderStopped() = Unit
    /** Called after [destination] connects and the encoder header has been written successfully. */
    fun connectionOpened(destination: LogstashDestination) = Unit
    /** Called when an established connection to [destination] is released. */
    fun connectionClosed(destination: LogstashDestination) = Unit
    /** Reports [cause] from connecting, writing, or gracefully shutting down [destination]. */
    fun connectionFailed(destination: LogstashDestination, cause: Throwable) = Unit
    /** Called on the producer after [event] is admitted to the queue, not necessarily before it is sent. */
    fun eventAppended(event: LogstashEvent) = Unit
    /** Reports a successful local batch write containing [event]; [byteCount] is its encoded size only. */
    fun eventSent(event: LogstashEvent, byteCount: Int) = Unit
    /** Reports an [event] discarded for [reason], counted in [LogstashAppender.droppedEventCount]. */
    fun eventDropped(event: LogstashEvent, reason: LogstashDropReason) = Unit
    /** Reports an encoding [cause] that prevents [event] from being sent; the writer continues. */
    fun eventFailed(event: LogstashEvent, cause: Throwable) = Unit
    /** Reports an unexpected terminal [cause] escaping the writer, excluding coroutine cancellation. */
    fun writerFailed(cause: Throwable) = Unit
}