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

@file:OptIn(ExperimentalCoroutinesApi::class, ExperimentalLoggingApi::class)

package dev.karmakrafts.skroll.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Exercises queue admission, connection recovery, framing, and lifecycle behavior with virtual time and sockets. */
@OptIn(ExperimentalLoggingApi::class)
class LogstashAppenderTest {
    private val logger = TestLogger()
    private val plain = LogstashEncoder { (it.message + "\n").encodeToByteArray() }

    /** Checks that both append paths defer socket I/O and a flush preserves their admission order. */
    @Test
    fun appendsAsynchronouslyAndFlushesInOrder() = runTest {
        val socket = RecordingSocket()
        val appender = LogstashAppender(config(socket), plain)
        try {
            appender.append(logger, Level.INFO, "one", null)
            appender.appendSuspend(logger, Level.INFO, "two", null)
            assertTrue(socket.writes.isEmpty())
            appender.flushSuspend()
            assertEquals("one\ntwo\n", socket.writes.joinToString(""))
            assertEquals(0, appender.droppedEventCount)
        }
        finally {
            appender.stopSuspend()
        }
        assertTrue(socket.isClosed)
    }

    /** Checks that the default timeout drops a second event while a one-slot queue is full. */
    @Test
    fun fullQueueDropsImmediatelyByDefault() = runTest {
        val gate = CompletableDeferred<Unit>()
        val socket = RecordingSocket()
        val dropped = mutableListOf<Pair<String, LogstashDropReason>>()
        val appender = LogstashAppender(
            config(socket).copy(
                ringBufferSize = 1,
                socketFactory = LogstashSocketFactory { _, _ -> gate.await(); socket },
                listeners = listOf(object : LogstashListener {
                    override fun eventDropped(event: LogstashEvent, reason: LogstashDropReason) {
                        dropped += event.message to reason
                    }
                })
            ), plain
        )
        try {
            runCurrent()
            appender.append(logger, Level.INFO, "accepted", null)
            appender.append(logger, Level.INFO, "dropped", null)
            assertEquals(1, appender.droppedEventCount)
            assertEquals(listOf("dropped" to LogstashDropReason.QUEUE_FULL), dropped)
            gate.complete(Unit)
            appender.flushSuspend()
            assertEquals("accepted\n", socket.writes.joinToString(""))
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Verifies timed admission drops once at expiry and shutdown separately accounts for the queued event. */
    @Test
    fun positiveAppendTimeoutWaitsThenDropsExactlyOnce() = runTest {
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                ringBufferSize = 1,
                appendTimeout = 50.milliseconds,
                socketFactory = LogstashSocketFactory { _, _ -> awaitCancellation() }), plain
        )
        try {
            runCurrent()
            appender.append(logger, Level.INFO, "one", null)
            val append = async { appender.appendSuspend(logger, Level.INFO, "two", null) }
            runCurrent()
            assertFalse(append.isCompleted)
            advanceTimeBy(50)
            runCurrent()
            append.await()
            assertEquals(1, appender.droppedEventCount)
        }
        finally {
            appender.stopSuspend()
        }
        assertEquals(2, appender.droppedEventCount)
    }

    /** Verifies negative-timeout admission suspends until the connection gate releases queue capacity. */
    @Test
    fun negativeAppendTimeoutWaitsUntilSpaceIsAvailable() = runTest {
        val gate = CompletableDeferred<Unit>()
        val socket = RecordingSocket()
        val appender = LogstashAppender(
            config(socket).copy(
                ringBufferSize = 1,
                appendTimeout = (-1).milliseconds,
                socketFactory = LogstashSocketFactory { _, _ -> gate.await(); socket }), plain
        )
        try {
            runCurrent()
            appender.append(logger, Level.INFO, "one", null)
            val append = async { appender.appendSuspend(logger, Level.INFO, "two", null) }
            runCurrent()
            assertFalse(append.isCompleted)
            gate.complete(Unit)
            append.await()
            appender.flushSuspend()
            assertEquals("one\ntwo\n", socket.writes.joinToString(""))
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks that shutdown counts both a dequeued, connection-blocked event and one still queued. */
    @Test
    fun shutdownAccountsForAnEventRemovedBeforeConnecting() = runTest {
        val dropped = mutableListOf<Pair<String, LogstashDropReason>>()
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                socketFactory = LogstashSocketFactory { _, _ -> awaitCancellation() },
                listeners = listOf(object : LogstashListener {
                    override fun eventDropped(event: LogstashEvent, reason: LogstashDropReason) {
                        dropped += event.message to reason
                    }
                })
            ), plain
        )
        appender.append(logger, Level.INFO, "in-flight", null)
        appender.append(logger, Level.INFO, "queued", null)
        runCurrent()
        appender.stopSuspend()
        assertEquals(
            setOf("in-flight" to LogstashDropReason.SHUTDOWN, "queued" to LogstashDropReason.SHUTDOWN), dropped.toSet()
        )
        assertEquals(2, appender.droppedEventCount)
        assertFalse(appender.isStarted)
    }

    /** Checks that immediate shutdown counts queued work even before the writer has executed. */
    @Test
    fun zeroGraceShutdownAccountsForEventsBeforeWriterStarts() = runTest {
        val appender = LogstashAppender(config(RecordingSocket()).copy(shutdownGracePeriod = 0.seconds), plain)
        appender.append(logger, Level.INFO, "queued", null)
        appender.stopSuspend()
        assertEquals(1, appender.droppedEventCount)
        assertFalse(appender.isStarted)
    }

    /** Verifies immediate failover to a secondary and the retry delay before returning to the primary. */
    @Test
    fun failoverReconnectionAndPerDestinationDelay() = runTest {
        val attempts = mutableListOf<Pair<String, Long>>()
        val socket = RecordingSocket()
        val appender = LogstashAppender(
            config(socket).copy(
                destinations = listOf(LogstashDestination("primary"), LogstashDestination("secondary")),
                socketFactory = LogstashSocketFactory { destination, _ ->
                    attempts += destination.host to testScheduler.currentTime
                    if (attempts.size <= 2) error("unavailable")
                    socket
                }), plain
        )
        try {
            appender.append(logger, Level.INFO, "retry", null)
            appender.flushSuspend()
            assertEquals(listOf("primary" to 0L, "secondary" to 0L, "primary" to 100L), attempts)
            assertEquals("retry\n", socket.writes.single())
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks that a failed write closes its socket and retries the pending bytes on a new connection. */
    @Test
    fun failedWritesReconnectAndRetryTheBatch() = runTest {
        val broken = RecordingSocket { error("broken pipe") }
        val recovered = RecordingSocket()
        var attempts = 0
        val appender = LogstashAppender(config(recovered).copy(socketFactory = LogstashSocketFactory { _, _ ->
            if (attempts++ == 0) broken else recovered
        }), plain)
        try {
            appender.append(logger, Level.INFO, "retry", null)
            appender.flushSuspend()
            assertTrue(broken.isClosed)
            assertEquals("retry\n", recovered.writes.single())
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks that a timed-out write is cancelled and retried through a working replacement socket. */
    @Test
    fun writeTimeoutReconnectsInsteadOfStallingTheQueue() = runTest {
        val blocked = RecordingSocket { awaitCancellation() }
        val recovered = RecordingSocket()
        var attempts = 0
        val appender = LogstashAppender(
            config(recovered).copy(
                writeTimeout = 50.milliseconds,
                socketFactory = LogstashSocketFactory { _, _ -> if (attempts++ == 0) blocked else recovered }), plain
        )
        try {
            appender.append(logger, Level.INFO, "retry", null)
            appender.flushSuspend()
            assertTrue(blocked.isClosed)
            assertEquals("retry\n", recovered.writes.single())
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Verifies that an unresponsive primary consumes only the configured connection timeout before failover. */
    @Test
    fun connectionTimeoutAttemptsTheNextDestination() = runTest {
        val socket = RecordingSocket()
        val attempts = mutableListOf<String>()
        val appender = LogstashAppender(
            config(socket).copy(
                destinations = listOf(LogstashDestination("primary"), LogstashDestination("secondary")),
                connectionTimeout = 25.milliseconds,
                socketFactory = LogstashSocketFactory { destination, _ ->
                    attempts += destination.host
                    if (destination.host == "primary") awaitCancellation()
                    socket
                }), plain
        )
        try {
            appender.append(logger, Level.INFO, "one", null)
            appender.flushSuspend()
            assertEquals(listOf("primary", "secondary"), attempts)
            assertEquals(25L, testScheduler.currentTime)
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks the configured heartbeat text and that an event restarts the idle countdown. */
    @Test
    fun idleKeepAliveUsesConfiguredBytesAndResetsAfterEvents() = runTest {
        val socket = RecordingSocket()
        val appender = LogstashAppender(
            config(socket).copy(keepAliveDuration = 100.milliseconds, keepAliveMessage = "PING\n"), plain
        )
        try {
            runCurrent()
            advanceTimeBy(100)
            runCurrent()
            assertEquals(listOf("PING\n"), socket.writes)
            advanceTimeBy(50)
            appender.append(logger, Level.INFO, "event", null)
            appender.flushSuspend()
            advanceTimeBy(99)
            runCurrent()
            assertEquals(2, socket.writes.size)
            advanceTimeBy(1)
            runCurrent()
            assertEquals("PING\n", socket.writes.last())
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks that round-robin expiration closes an idle connection and opens the next target. */
    @Test
    fun roundRobinTtlRotatesConnectionsWhileIdle() = runTest {
        val sockets = mutableListOf<RecordingSocket>()
        val destinations = mutableListOf<String>()
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                destinations = listOf(LogstashDestination("one"), LogstashDestination("two")),
                connectionStrategy = RoundRobinStrategy(100.milliseconds),
                socketFactory = LogstashSocketFactory { destination, _ ->
                    destinations += destination.host
                    RecordingSocket().also { sockets += it }
                }), plain
        )
        try {
            runCurrent()
            advanceTimeBy(100)
            runCurrent()
            assertEquals(listOf("one", "two"), destinations)
            assertTrue(sockets.first().isClosed)
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks that secondary expiration resets selection to primary regardless of the minimum lifetime. */
    @Test
    fun secondaryTtlReturnsToPrimaryEvenBeforeMinimumConnectionTime() = runTest {
        val attempts = mutableListOf<String>()
        val sockets = mutableListOf<RecordingSocket>()
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                destinations = listOf(LogstashDestination("primary"), LogstashDestination("secondary")),
                connectionStrategy = PreferPrimaryStrategy(secondaryConnectionTTL = 100.milliseconds),
                socketFactory = LogstashSocketFactory { destination, _ ->
                    attempts += destination.host
                    if (attempts.size == 1) error("primary unavailable")
                    RecordingSocket().also { sockets += it }
                }), plain
        )
        try {
            runCurrent()
            advanceTimeBy(100)
            runCurrent()
            assertEquals(listOf("primary", "secondary", "primary"), attempts)
            assertTrue(sockets.first().isClosed)
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Verifies that empty heartbeat text sends nothing and a zero batch limit writes each event separately. */
    @Test
    fun emptyHeartbeatDisablesKeepAliveAndZeroBufferWritesEachEvent() = runTest {
        val socket = RecordingSocket()
        val appender = LogstashAppender(
            config(socket).copy(
                keepAliveDuration = 10.milliseconds, keepAliveMessage = "", writeBufferSize = 0
            ), plain
        )
        try {
            appender.append(logger, Level.INFO, "one", null)
            appender.append(logger, Level.INFO, "two", null)
            appender.flushSuspend()
            advanceTimeBy(100)
            runCurrent()
            assertEquals(listOf("one\n", "two\n"), socket.writes)
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks that an out-of-range strategy result terminates the writer, fails a flush, and counts pending work. */
    @Test
    fun invalidCustomStrategyStopsWriterAndReleasesPendingFlush() = runTest {
        val failed = CompletableDeferred<Throwable>()
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                connectionStrategy = object : DestinationConnectionStrategy {
                override fun selectDestination(
                    destinationCount: Int, previousIndex: Int, connectionDuration: Duration?
                ) = -2
            }, listeners = listOf(object : LogstashListener {
                override fun writerFailed(cause: Throwable) {
                    failed.complete(cause)
                }
            })
            ), plain
        )
        appender.append(logger, Level.INFO, "bad strategy", null)
        assertFailsWith<IllegalStateException> { appender.flushSuspend() }
        assertTrue(failed.await() is IllegalArgumentException)
        appender.stopSuspend()
        assertEquals(1, appender.droppedEventCount)
    }

    /** Verifies that listener exceptions and one encoding failure do not prevent delivery of the next event. */
    @Test
    fun encodingAndListenerFailuresDoNotStopSubsequentEvents() = runTest {
        val failed = mutableListOf<String>()
        val socket = RecordingSocket()
        val appender = LogstashAppender(config(socket).copy(listeners = listOf(object : LogstashListener {
            override fun connectionOpened(destination: LogstashDestination) {
                error("listener")
            }

            override fun eventFailed(event: LogstashEvent, cause: Throwable) {
                failed += event.message
            }
        })), LogstashEncoder { if (it.message == "bad") error("encoder") else plain.encode(it) })
        try {
            appender.append(logger, Level.INFO, "bad", null)
            appender.append(logger, Level.INFO, "good", null)
            appender.flushSuspend()
            assertEquals(listOf("bad"), failed)
            assertEquals("good\n", socket.writes.single())
            assertEquals(0, appender.droppedEventCount)
            assertTrue(appender.isStarted)
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks filtering, header/event/footer order, idempotent stop, post-stop drops, and restart rejection. */
    @Test
    fun filterRunsBeforeEncodingAndShutdownDrainsWithHeaderAndFooter() = runTest {
        val socket = RecordingSocket()
        val appender = LogstashAppender(config(socket), object : LogstashEncoder {
            override fun encode(event: LogstashEvent) = plain.encode(event)
            override fun header() = "HEADER\n".encodeToByteArray()
            override fun footer() = "FOOTER\n".encodeToByteArray()
        }, filter = Filter { _, level, _, _ -> level >= Level.INFO })
        appender.append(logger, Level.DEBUG, "filtered", null)
        appender.appendSuspend(logger, Level.DEBUG, "filtered suspend", null)
        appender.append(logger, Level.INFO, "accepted", null)
        appender.stopSuspend()
        assertEquals("HEADER\naccepted\nFOOTER\n", socket.writes.joinToString(""))
        assertTrue(socket.isClosed)
        appender.stopSuspend()
        appender.append(logger, Level.INFO, "after stop", null)
        assertEquals(1, appender.droppedEventCount)
        assertFailsWith<IllegalStateException> { appender.start() }
    }

    /** Verifies that the flush barrier times out while the writer cannot establish a connection. */
    @Test
    fun flushTimesOutWhenDestinationIsUnavailable() = runTest {
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                flushTimeout = 50.milliseconds, socketFactory = LogstashSocketFactory { _, _ -> awaitCancellation() }),
            plain
        )
        try {
            appender.append(logger, Level.INFO, "offline", null)
            assertFailsWith<TimeoutCancellationException> { appender.flushSuspend() }
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Checks that cancelling a producer waiting for capacity accounts for its undelivered event. */
    @Test
    fun cancelledProducerDoesNotLeaveAnEventInTheQueue() = runTest {
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                ringBufferSize = 1,
                appendTimeout = (-1).seconds,
                socketFactory = LogstashSocketFactory { _, _ -> awaitCancellation() }), plain
        )
        runCurrent()
        appender.append(logger, Level.INFO, "one", null)
        val producer = launch { appender.appendSuspend(logger, Level.INFO, "cancelled", null) }
        runCurrent()
        producer.cancel()
        producer.join()
        appender.stopSuspend()
        assertEquals(2, appender.droppedEventCount)
    }

    /** Checks that shutdown releases a suspended producer normally and accounts for both unsent events. */
    @Test
    fun shutdownReleasesBlockedProducerWithoutCancellingItsCaller() = runTest {
        val appender = LogstashAppender(
            config(RecordingSocket()).copy(
                ringBufferSize = 1,
                appendTimeout = (-1).seconds,
                socketFactory = LogstashSocketFactory { _, _ -> awaitCancellation() }), plain
        )
        runCurrent()
        appender.append(logger, Level.INFO, "queued", null)
        val producer = async { appender.appendSuspend(logger, Level.INFO, "waiting", null) }
        runCurrent()
        appender.stopSuspend()
        producer.await()
        assertEquals(2, appender.droppedEventCount)
    }

    /** Verifies that an unstarted appender drops input and can stop without opening a connection. */
    @Test
    fun manualStartAndStopWithoutStartingAreSafe() = runTest {
        var connections = 0
        val dropped = mutableListOf<LogstashDropReason>()
        val appender = LogstashAppender(config(RecordingSocket()).copy(socketFactory = LogstashSocketFactory { _, _ ->
            connections++
            RecordingSocket()
        }, listeners = listOf(object : LogstashListener {
            override fun eventDropped(event: LogstashEvent, reason: LogstashDropReason) {
                dropped += reason
            }
        })), autoStart = false)
        assertFalse(appender.isStarted)
        appender.append(logger, Level.INFO, "not started", null)
        appender.stopSuspend()
        assertEquals(0, connections)
        assertEquals(1, appender.droppedEventCount)
        assertEquals(listOf(LogstashDropReason.NOT_STARTED), dropped)
    }

    /** Checks listeners and the encoder see the captured event and a complete connection lifecycle. */
    @Test
    fun listenersObserveCapturedEventAndConnectionLifecycle() = runTest {
        val socket = RecordingSocket()
        val lifecycle = mutableListOf<String>()
        val connections = mutableListOf<LogstashDestination>()
        val appended = mutableListOf<LogstashEvent>()
        val encoded = mutableListOf<LogstashEvent>()
        val sent = mutableListOf<Pair<LogstashEvent, Int>>()
        val listener = object : LogstashListener {
            override fun appenderStarted() {
                lifecycle += "started"
            }

            override fun connectionOpened(destination: LogstashDestination) {
                connections += destination
                lifecycle += "opened"
            }

            override fun eventAppended(event: LogstashEvent) {
                appended += event
            }

            override fun eventSent(event: LogstashEvent, byteCount: Int) {
                sent += event to byteCount
            }

            override fun connectionClosed(destination: LogstashDestination) {
                connections += destination
                lifecycle += "closed"
            }

            override fun appenderStopped() {
                lifecycle += "stopped"
            }
        }
        val appender = LogstashAppender(config(socket).copy(listeners = listOf(listener)), LogstashEncoder {
            encoded += it
            plain.encode(it)
        })
        try {
            val marker = object : Marker {
                override val key = "logstash-listener-key"
                override val name = "logstash-listener"
                override var isEnabled = true
            }
            appender.appendSuspend(logger, Level.WARN, "ä", marker)
            val event = appended.single()
            assertSame(logger, event.logger)
            assertEquals("test.logger", event.loggerName)
            assertEquals(Level.WARN, event.level)
            assertEquals("ä", event.message)
            assertEquals("logstash-listener", event.markerName)
            appender.flushSuspend()
            assertSame(event, encoded.single())
            assertSame(event, sent.single().first)
            assertEquals(3, sent.single().second)
            assertEquals(listOf("ä\n"), socket.writes)
        }
        finally {
            appender.stopSuspend()
        }
        assertEquals(listOf("started", "opened", "closed", "stopped"), lifecycle)
        assertEquals(List(2) { LogstashDestination("localhost") }, connections)
        assertEquals(0, appender.droppedEventCount)
    }

    /** Checks batches use UTF-8 byte lengths, retain whole oversized events, and report individual event sizes. */
    @Test
    fun batchingUsesEncodedBytesAndDoesNotSplitOversizedEvents() = runTest {
        val socket = RecordingSocket()
        val sent = mutableListOf<Pair<String, Int>>()
        val appender = LogstashAppender(
            config(socket).copy(writeBufferSize = 6, listeners = listOf(object : LogstashListener {
                override fun eventSent(event: LogstashEvent, byteCount: Int) {
                    sent += event.message to byteCount
                }
            })), plain
        )
        try {
            listOf("ä", "ä", "🌍🌍", "z", "🌍").forEach { appender.append(logger, Level.INFO, it, null) }
            appender.flushSuspend()
            assertEquals(listOf("ä\nä\n", "🌍🌍\n", "z\n", "🌍\n"), socket.writes)
            assertEquals(listOf("ä" to 3, "ä" to 3, "🌍🌍" to 9, "z" to 2, "🌍" to 5), sent)
            assertEquals(0, appender.droppedEventCount)
        }
        finally {
            appender.stopSuspend()
        }
    }

    /** Verifies later caller mutations cannot change destinations, listeners, or the raw heartbeat payload. */
    @Test
    fun constructionSnapshotsMutableTransportSettings() = runTest {
        val socket = RecordingSocket()
        val destinations = mutableListOf(LogstashDestination("original"))
        val connected = mutableListOf<String>()
        val sent = mutableListOf<String>()
        val listeners = mutableListOf<LogstashListener>(object : LogstashListener {
            override fun connectionOpened(destination: LogstashDestination) {
                connected += destination.host
            }

            override fun eventSent(event: LogstashEvent, byteCount: Int) {
                sent += event.message
            }
        })
        val heartbeat = "RAW\n".encodeToByteArray()
        val appender = LogstashAppender(
            config(socket).copy(
                destinations = destinations,
                listeners = listeners,
                keepAliveDuration = 10.milliseconds,
                keepAliveMessage = "not raw",
                keepAliveBytes = heartbeat
            ), plain, autoStart = false
        )
        destinations.clear()
        listeners.clear()
        heartbeat.fill(0)
        try {
            appender.start()
            appender.start()
            runCurrent()
            advanceTimeBy(10)
            runCurrent()
            assertEquals(listOf("original"), connected)
            assertEquals(listOf("RAW\n"), socket.writes)
            appender.appendSuspend(logger, Level.INFO, "accepted", null)
            appender.flushSuspend()
            assertEquals(listOf("accepted"), sent)
            assertEquals(listOf("RAW\n", "accepted\n"), socket.writes)
        }
        finally {
            appender.stopSuspend()
        }
    }

    private fun TestScope.config(socket: RecordingSocket) = LogstashConfig(
        destinations = listOf(LogstashDestination("localhost")),
        socketFactory = LogstashSocketFactory { _, _ -> socket },
        reconnectionDelay = 100.milliseconds,
        shutdownGracePeriod = 100.milliseconds,
        dispatcher = StandardTestDispatcher(testScheduler),
        timeSource = testScheduler.timeSource
    )
}