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

/** A TCP destination. IPv6 literals in [parse] must be enclosed in brackets. */
@ExperimentalLoggingApi
data class LogstashDestination(val host: String, val port: Int = 4560) {
    init {
        require(host.isNotBlank() && host.none { it.isWhitespace() || it in "[],/" }) { "Invalid destination host" }
        require(port in 0..65535) { "Destination port must be in 0..65535" }
    }

    companion object {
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
 * Immutable programmatic TCP appender configuration, with LogstashTcpSocketAppender defaults.
 *
 * [appendTimeout] is zero to drop on a full queue, negative to wait indefinitely, or positive to wait
 * for that duration. [connectionTimeout] and [writeTimeout] are zero to disable their timeout.
 * [keepAliveDuration] is null to disable heartbeats; [keepAliveMessage] is sent verbatim as UTF-8.
 * Use [keepAliveBytes] for another charset. [writeBufferSize] zero disables batching.
 *
 * [tls] enables TLS and configures Ktor's TLS builder. It is supported on JVM/Android only.
 * Native TLS requests fail at construction rather than silently falling back to plaintext.
 * [socketOptions] configures low-level TCP options. [socketFactory] permits custom transports.
 * Callbacks and strategies must be thread-safe, fast, and must not flush or stop this appender.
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