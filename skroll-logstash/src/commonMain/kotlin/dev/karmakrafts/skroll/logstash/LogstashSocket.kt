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
import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.Socket
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.openReadChannel
import io.ktor.network.sockets.openWriteChannel
import io.ktor.network.tls.tls
import io.ktor.utils.io.cancel
import io.ktor.utils.io.close
import io.ktor.utils.io.readByte
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Creates writer-owned connections; connection attempts must respond to coroutine cancellation. */
@ExperimentalLoggingApi
fun interface LogstashSocketFactory {
    /** Opens [destination] using [config], releasing partially acquired resources if the attempt fails. */
    suspend fun connect(destination: LogstashDestination, config: LogstashConfig): LogstashSocket
}

/** Writer transport whose suspending operations must be cancellable and whose close is nonblocking and idempotent. */
@ExperimentalLoggingApi
interface LogstashSocket {
    /** Whether the transport has closed or detected peer closure. */
    val isClosed: Boolean
    /** Writes all of [bytes], potentially buffering them until [flush]. */
    suspend fun write(bytes: ByteArray)
    /** Flushes buffered output locally without requiring a remote acknowledgement. */
    suspend fun flush()
    /** Finishes output gracefully; the default flushes and then closes the transport. */
    suspend fun shutdown() {
        flush(); close()
    }

    /** Releases transport resources without blocking; safe to call again after shutdown or failure. */
    fun close()
}

/**
 * Ktor TCP transport with configurable socket options and optional TLS.
 * Each connection owns its selector and I/O scope; inbound bytes are discarded to detect peer closure.
 * TLS uses the destination host as the server name before applying the caller's TLS customization.
 */
@ExperimentalLoggingApi
object KtorLogstashSocketFactory : LogstashSocketFactory {
    override suspend fun connect(destination: LogstashDestination, config: LogstashConfig): LogstashSocket {
        val selector = SelectorManager(Dispatchers.IO)
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        var socket: Socket? = null
        try {
            val tcp =
                aSocket(selector).tcp().connect(destination.host, destination.port, configure = config.socketOptions)
            socket = tcp
            val connection = config.tls?.let { configure ->
                tcp.tls(scope.coroutineContext) {
                    serverName = destination.host
                    configure()
                }
            } ?: tcp
            socket = connection
            val output = connection.openWriteChannel(autoFlush = false)
            val input = connection.openReadChannel()
            val result = object : LogstashSocket {
                override val isClosed: Boolean get() = connection.socketContext.isCompleted || input.isClosedForRead
                override suspend fun write(bytes: ByteArray) = output.writeFully(bytes)
                override suspend fun flush() = output.flush()
                override suspend fun shutdown() {
                    output.flushAndClose()
                    connection.close()
                    connection.socketContext.join()
                    tcp.socketContext.join()
                }

                override fun close() {
                    output.close(CancellationException("Logstash connection closed"))
                    input.cancel()
                    connection.close()
                    tcp.close()
                    scope.cancel()
                    tcp.socketContext.invokeOnCompletion { selector.close() }
                }
            }
            scope.launch {
                try {
                    while (!input.isClosedForRead) input.readByte()
                } catch (_: Exception) {
                    // The writer observes closure and performs reconnection.
                }
                finally {
                    connection.close()
                }
            }
            return result
        } catch (cause: Throwable) {
            socket?.close()
            scope.cancel()
            selector.close()
            throw cause
        }
    }
}

internal expect val supportsLogstashTls: Boolean