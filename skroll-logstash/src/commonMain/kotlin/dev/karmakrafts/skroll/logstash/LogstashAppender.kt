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
import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.logstash.LogstashCommand.Event
import dev.karmakrafts.skroll.logstash.LogstashCommand.Flush
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedSendChannelException
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicLong
import kotlin.time.Clock.System
import kotlin.time.Duration

/**
 * Queues formatted Skroll messages for encoding and TCP transmission by a single coroutine writer.
 *
 * Queue saturation follows [LogstashConfig.appendTimeout]; blocking append calls can therefore wait.
 * Flush operations are FIFO barriers for accepted events, not acknowledgements from Logstash.
 * Reconnecting after a partial write can lose or duplicate events. Stop the appender on shutdown;
 * it cannot be restarted once stopped.
 *
 * @param config Transport, queue, and lifecycle settings, defensively copied into [LogstashAppender.config].
 * @property encoder Converts captured events to framed bytes on the writer coroutine.
 * @param pattern Formatting pattern exposed to Skroll; defaults to the message alone.
 * @param formatter Formatter exposed to Skroll; defaults to leaving messages unchanged.
 * @param filter Predicate checked before an event is captured or queued.
 * @param name Optional appender identifier.
 * @param autoStart Whether construction starts the writer; otherwise call [start] explicitly.
 */
@ExperimentalLoggingApi
class LogstashAppender(
    config: LogstashConfig,
    val encoder: LogstashEncoder = LogstashJsonEncoder(),
    override val pattern: String = "{{message}}",
    override val formatter: Formatter = Formatter.identity,
    override val filter: Filter = Filter.always,
    override val name: String? = null,
    autoStart: Boolean = true
) : Appender, AutoCloseable {
    /** Settings snapshot with copied destination and listener lists and copied keep-alive bytes. */
    val config: LogstashConfig = config.copy(
        destinations = config.destinations.toList(),
        listeners = config.listeners.toList(),
        keepAliveBytes = config.keepAliveBytes?.copyOf()
    )
    private val started = AtomicBoolean(false)
    private val stopped = AtomicBoolean(false)
    private val dropped = AtomicLong(0)
    private val scope = CoroutineScope(SupervisorJob() + this.config.dispatcher)
    private val queue = Channel<LogstashCommand>(this.config.ringBufferSize, onUndeliveredElement = ::undelivered)
    private val worker = scope.launch(start = CoroutineStart.LAZY) {
        try {
            if (started.load()) {
                notify { appenderStarted() }
                LogstashWriter(this@LogstashAppender, queue).run()
            }
        } catch (cause: CancellationException) {
            throw cause
        } catch (cause: Throwable) {
            notify { writerFailed(cause) }
        }
    }.also { job ->
        job.invokeOnCompletion {
            stopped.store(true)
            queue.cancel()
            notify { appenderStopped() }
            scope.cancel()
        }
    }

    /** Whether startup has been requested and shutdown or writer termination has not occurred. */
    val isStarted: Boolean get() = started.load() && !stopped.load()
    /** Number of events discarded by lifecycle or queue handling; encoding failures are excluded. */
    val droppedEventCount: Long get() = dropped.load()

    init {
        if (autoStart) start()
    }

    /** Starts the writer once; repeated calls are harmless unless the appender has already stopped. */
    fun start() {
        check(!stopped.load()) { "A stopped LogstashAppender cannot be restarted" }
        if (started.compareAndSet(false, true)) worker.start()
    }

    override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
        if (!filter(logger, level, message, marker)) return
        val command = event(logger, level, message, marker)
        if (!tryAppend(command)) runBlocking { enqueue(command) }
    }

    @ExperimentalLoggingApi
    override suspend fun appendSuspend(logger: Logger, level: Level, message: String, marker: Marker?) {
        if (!filter(logger, level, message, marker)) return
        val command = event(logger, level, message, marker)
        if (!tryAppend(command)) enqueue(command)
    }

    @OptIn(ExperimentalLoggingApi::class)
    override fun flush() = runBlocking { flushSuspend() }

    @ExperimentalLoggingApi
    override suspend fun flushSuspend() {
        if (!started.load()) return
        withTimeout(config.flushTimeout) {
            if (stopped.load()) {
                worker.join()
                return@withTimeout
            }
            val completion = CompletableDeferred<Unit>()
            try {
                queue.send(Flush(completion))
            } catch (_: ClosedSendChannelException) {
                worker.join()
                return@withTimeout
            }
            completion.await()
        }
    }

    /** Blocks while [stopSuspend] drains accepted events and releases writer resources. */
    fun stop() = runBlocking { stopSuspend() }

    /**
     * Rejects new events and drains the queue within [LogstashConfig.shutdownGracePeriod], then cancels the writer.
     * Cleanup waits for writer termination even if the caller is cancelled. Stopping is irreversible.
     */
    suspend fun stopSuspend() {
        stopped.store(true)
        queue.close()
        worker.start()
        try {
            if (withTimeoutOrNull(config.shutdownGracePeriod) { worker.join(); true } == null) worker.cancel()
        }
        finally {
            withContext(NonCancellable) { worker.cancelAndJoin() }
        }
    }

    override fun close() = stop()

    private fun event(logger: Logger, level: Level, message: String, marker: Marker?) = Event(
        LogstashEvent(System.now(), logger, logger.context[Name]?.name, level, message, marker?.name)
    )

    private fun tryAppend(command: Event): Boolean {
        if (!isStarted) {
            drop(command, LogstashDropReason.NOT_STARTED)
            return true
        }
        val result = queue.trySend(command)
        if (result.isSuccess) {
            notify { eventAppended(command.event) }
            return true
        }
        if (result.isClosed || config.appendTimeout == Duration.ZERO) {
            drop(command, if (result.isClosed) LogstashDropReason.SHUTDOWN else LogstashDropReason.QUEUE_FULL)
            return true
        }
        return false
    }

    private suspend fun enqueue(command: Event) {
        try {
            val sent = if (config.appendTimeout < Duration.ZERO || config.appendTimeout == Duration.INFINITE) {
                queue.send(command)
                true
            }
            else withTimeoutOrNull(config.appendTimeout) { queue.send(command); true } ?: false
            if (sent) notify { eventAppended(command.event) }
            else drop(command, LogstashDropReason.QUEUE_FULL)
        } catch (_: ClosedSendChannelException) {
            drop(command, LogstashDropReason.SHUTDOWN)
        }
    }

    internal fun notify(block: LogstashListener.() -> Unit) {
        config.listeners.forEach { listener ->
            try {
                listener.block()
            } catch (_: Throwable) {
                // Listener failures must not take down a logging producer or the socket writer.
            }
        }
    }

    internal fun drop(command: Event, reason: LogstashDropReason) {
        if (command.completed.compareAndSet(false, true)) {
            dropped.fetchAndAdd(1)
            notify { eventDropped(command.event, reason) }
        }
    }

    private fun undelivered(command: LogstashCommand) {
        when (command) {
            is Event -> drop(
                command, if (stopped.load()) LogstashDropReason.SHUTDOWN else LogstashDropReason.QUEUE_FULL
            )

            is Flush -> command.completion.completeExceptionally(IllegalStateException("Appender stopped before flushing"))
        }
    }
}

@ExperimentalLoggingApi
internal sealed interface LogstashCommand {
    class Event(val event: LogstashEvent) : LogstashCommand {
        val completed = AtomicBoolean(false)
    }

    class Flush(val completion: CompletableDeferred<Unit>) : LogstashCommand
}