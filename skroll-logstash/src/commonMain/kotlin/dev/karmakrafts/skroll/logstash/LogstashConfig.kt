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
import io.ktor.network.sockets.SocketOptions.TCPClientSocketOptions
import io.ktor.network.tls.TLSConfigBuilder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlin.time.TimeSource.Monotonic

/**
 * TCP endpoint used by the Logstash writer.
 *
 * @property host Nonblank host without whitespace, brackets, commas, or slashes; IPv6 is stored unbracketed.
 * @property port TCP port in 0..65535, defaulting to 4560.
 */
@ExperimentalLoggingApi
data class LogstashDestination(val host: String, val port: Int = 4560) {
    init {
        require(host.isNotBlank() && host.none { it.isWhitespace() || it in "[],/" }) { "Invalid destination host" }
        require(port in 0..65535) { "Destination port must be in 0..65535" }
    }

    /** Parses textual endpoints with an optional port. */
    companion object {
        /**
         * Parses a trimmed hostname or bracketed IPv6 literal, optionally followed by `:port`.
         * An omitted port uses 4560. Invalid endpoint syntax, disallowed host characters, or invalid
         * ports throw [IllegalArgumentException]; hostnames and IPv6 contents are not resolved or validated here.
         *
         * @param value Endpoint such as `localhost:4560` or `[::1]:4560`.
         */
        fun parse(value: String): LogstashDestination {
            val destination = value.trim()
            val host: String
            val suffix: String
            if (destination.startsWith('[')) {
                val end = destination.indexOf(']')
                require(end > 1) { "Invalid bracketed destination: $value" }
                host = destination.substring(1, end)
                suffix = destination.substring(end + 1)
            }
            else {
                require(destination.count { it == ':' } <= 1) { "IPv6 destinations must be bracketed" }
                host = destination.substringBefore(':')
                suffix = destination.removePrefix(host)
            }
            require(suffix.isEmpty() || suffix.startsWith(':')) { "Invalid destination: $value" }
            val port = if (suffix.isEmpty()) 4560
            else {
                val text = suffix.drop(1)
                require(text.isNotEmpty() && text.all { it in '0'..'9' }) { "Invalid destination port: $value" }
                requireNotNull(text.toIntOrNull()) { "Invalid destination port: $value" }
            }
            return LogstashDestination(host, port)
        }
    }
}

/**
 * Programmatic settings validated when constructed and snapshotted by [LogstashAppender].
 *
 * Callbacks and strategies must be fast and safe for their calling threads. Listener callbacks must
 * not flush or stop the appender because they may execute on its writer. Collections and byte arrays
 * supplied here are not copied until an appender is constructed.
 *
 * @property destinations Nonempty ordered targets; index zero is the primary for [PreferPrimaryStrategy].
 * @property connectionStrategy Chooses targets and optional connection lifetimes.
 * @property ringBufferSize Queue capacity, required to be a positive power of two.
 * @property appendTimeout Wait on a full queue: zero drops immediately, negative or positive infinity waits
 * indefinitely, and other positive values bound the wait.
 * @property reconnectionDelay Positive, finite minimum interval between attempts to the same destination.
 * @property connectionTimeout Nonnegative, finite limit for connecting and TLS setup; zero disables the limit.
 * @property writeTimeout Nonnegative, finite limit for each write/flush or graceful socket shutdown;
 * zero disables the limit.
 * @property writeBufferSize Nonnegative target byte size for batches; zero sends events individually.
 * Oversized events are not split, and queued batches also flush when the queue becomes idle.
 * @property keepAliveDuration Positive, finite idle interval for heartbeats, or null to disable them.
 * @property keepAliveMessage Verbatim UTF-8 heartbeat payload when [keepAliveBytes] is null.
 * @property keepAliveBytes Raw heartbeat payload overriding [keepAliveMessage]; an empty payload sends nothing.
 * @property shutdownGracePeriod Nonnegative, finite time allowed to drain accepted events before cancellation.
 * @property flushTimeout Positive, finite limit for waiting on a flush barrier.
 * @property tls Optional Ktor TLS customization; null uses plaintext. The built-in transport supports TLS
 * only on JVM/Android, and rejects Native TLS at configuration construction.
 * @property socketOptions Low-level TCP options used by the built-in socket factory.
 * @property socketFactory Transport provider used for connection attempts.
 * @property listeners Lifecycle and event observers whose exceptions are isolated by the appender.
 * @property dispatcher Execution dispatcher for the single writer coroutine.
 * @property timeSource Clock for connection lifetimes, idle intervals, and per-destination retry timing.
 */
@ExperimentalLoggingApi
data class LogstashConfig(
    val destinations: List<LogstashDestination>,
    val connectionStrategy: DestinationConnectionStrategy = PreferPrimaryStrategy(),
    val ringBufferSize: Int = 8192,
    val appendTimeout: Duration = Duration.ZERO,
    val reconnectionDelay: Duration = 30.seconds,
    val connectionTimeout: Duration = 5.seconds,
    val writeTimeout: Duration = Duration.ZERO,
    val writeBufferSize: Int = 8192,
    val keepAliveDuration: Duration? = null,
    val keepAliveMessage: String = "\n",
    val keepAliveBytes: ByteArray? = null,
    val shutdownGracePeriod: Duration = 60.seconds,
    val flushTimeout: Duration = 60.seconds,
    val tls: (TLSConfigBuilder.() -> Unit)? = null,
    val socketOptions: TCPClientSocketOptions.() -> Unit = {},
    val socketFactory: LogstashSocketFactory = KtorLogstashSocketFactory,
    val listeners: List<LogstashListener> = emptyList(),
    val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
    val timeSource: TimeSource = Monotonic
) {
    init {
        require(destinations.isNotEmpty()) { "At least one destination is required" }
        require(ringBufferSize > 0 && ringBufferSize and (ringBufferSize - 1) == 0) {
            "ringBufferSize must be a positive power of two"
        }
        require(writeBufferSize >= 0) { "writeBufferSize must not be negative" }
        require(reconnectionDelay.isFinite() && reconnectionDelay > Duration.ZERO) { "reconnectionDelay must be positive and finite" }
        require(connectionTimeout.isFinite() && connectionTimeout >= Duration.ZERO) { "Invalid connectionTimeout" }
        require(writeTimeout.isFinite() && writeTimeout >= Duration.ZERO) { "Invalid writeTimeout" }
        require(keepAliveDuration == null || keepAliveDuration.isFinite() && keepAliveDuration > Duration.ZERO) { "Invalid keepAliveDuration" }
        require(shutdownGracePeriod.isFinite() && shutdownGracePeriod >= Duration.ZERO) { "Invalid shutdownGracePeriod" }
        require(flushTimeout.isFinite() && flushTimeout > Duration.ZERO) { "Invalid flushTimeout" }
        require(tls == null || socketFactory !== KtorLogstashSocketFactory || supportsLogstashTls) {
            "Ktor TLS is supported on JVM and Android, not on Native"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as LogstashConfig

        if (ringBufferSize != other.ringBufferSize) return false
        if (writeBufferSize != other.writeBufferSize) return false
        if (destinations != other.destinations) return false
        if (connectionStrategy != other.connectionStrategy) return false
        if (appendTimeout != other.appendTimeout) return false
        if (reconnectionDelay != other.reconnectionDelay) return false
        if (connectionTimeout != other.connectionTimeout) return false
        if (writeTimeout != other.writeTimeout) return false
        if (keepAliveDuration != other.keepAliveDuration) return false
        if (keepAliveMessage != other.keepAliveMessage) return false
        if (!keepAliveBytes.contentEquals(other.keepAliveBytes)) return false
        if (shutdownGracePeriod != other.shutdownGracePeriod) return false
        if (flushTimeout != other.flushTimeout) return false
        if (tls != other.tls) return false
        if (socketOptions != other.socketOptions) return false
        if (socketFactory != other.socketFactory) return false
        if (listeners != other.listeners) return false
        if (dispatcher != other.dispatcher) return false
        if (timeSource != other.timeSource) return false

        return true
    }

    override fun hashCode(): Int {
        var result = ringBufferSize
        result = 31 * result + writeBufferSize
        result = 31 * result + destinations.hashCode()
        result = 31 * result + connectionStrategy.hashCode()
        result = 31 * result + appendTimeout.hashCode()
        result = 31 * result + reconnectionDelay.hashCode()
        result = 31 * result + connectionTimeout.hashCode()
        result = 31 * result + writeTimeout.hashCode()
        result = 31 * result + keepAliveDuration.hashCode()
        result = 31 * result + keepAliveMessage.hashCode()
        result = 31 * result + (keepAliveBytes?.contentHashCode() ?: 0)
        result = 31 * result + shutdownGracePeriod.hashCode()
        result = 31 * result + flushTimeout.hashCode()
        result = 31 * result + tls.hashCode()
        result = 31 * result + socketOptions.hashCode()
        result = 31 * result + socketFactory.hashCode()
        result = 31 * result + listeners.hashCode()
        result = 31 * result + dispatcher.hashCode()
        result = 31 * result + timeSource.hashCode()
        return result
    }
}