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

package dev.karmakrafts.skroll.config.appender

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.config.SerializableFilter
import dev.karmakrafts.skroll.config.logstash.LogstashConnectionStrategy
import dev.karmakrafts.skroll.config.logstash.LogstashConnectionStrategy.PreferPrimary
import dev.karmakrafts.skroll.config.logstash.LogstashJsonEncoder
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import dev.karmakrafts.skroll.logstash.LogstashConfig
import dev.karmakrafts.skroll.logstash.LogstashDestination
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Serializable TCP appender options. Durations are ISO-8601 strings; destinations use host[:port]. */
@ExperimentalLoggingApi
@SerialName("logstash")
@Serializable
data class LogstashAppender(
    val destinations: RefOrValue<List<RefOrValue<String>>>,
    override val pattern: RefOrValue<String> = Value("{{message}}"),
    override val formatter: RefOrValue<String> = Value("default"),
    override val filter: RefOrValue<SerializableFilter> = Value(SerializableFilter()),
    override val name: RefOrValue<String?> = Value(null),
    @SerialName("connection_strategy") val connectionStrategy: RefOrValue<LogstashConnectionStrategy> = Value(
        PreferPrimary()
    ),
    @SerialName("ring_buffer_size") val ringBufferSize: RefOrValue<Int> = Value(8192),
    @SerialName("append_timeout") val appendTimeout: RefOrValue<Duration> = Value(Duration.ZERO),
    @SerialName("reconnection_delay") val reconnectionDelay: RefOrValue<Duration> = Value(30.seconds),
    @SerialName("connection_timeout") val connectionTimeout: RefOrValue<Duration> = Value(5.seconds),
    @SerialName("write_timeout") val writeTimeout: RefOrValue<Duration> = Value(Duration.ZERO),
    @SerialName("write_buffer_size") val writeBufferSize: RefOrValue<Int> = Value(8192),
    @SerialName("keep_alive_duration") val keepAliveDuration: RefOrValue<Duration?> = Value(null),
    @SerialName("keep_alive_message") val keepAliveMessage: RefOrValue<String> = Value("\n"),
    @SerialName("keep_alive_bytes") val keepAliveBytes: RefOrValue<ByteArray?> = Value(null),
    @SerialName("shutdown_grace_period") val shutdownGracePeriod: RefOrValue<Duration> = Value(60.seconds),
    @SerialName("flush_timeout") val flushTimeout: RefOrValue<Duration> = Value(60.seconds),
    val tls: RefOrValue<Boolean> = Value(false),
    val encoder: RefOrValue<LogstashJsonEncoder> = Value(LogstashJsonEncoder())
) : AbstractSerializableAppender() {
    internal fun asLogstashConfig(): LogstashConfig = LogstashConfig(
        destinations = destinations.resolveTemplate(config)
            .map { LogstashDestination.parse(it.resolveTemplate(config)) },
        connectionStrategy = connectionStrategy.resolveTemplate(config).asStrategy(config),
        ringBufferSize = ringBufferSize.resolveTemplate(config),
        appendTimeout = appendTimeout.resolveTemplate(config),
        reconnectionDelay = reconnectionDelay.resolveTemplate(config),
        connectionTimeout = connectionTimeout.resolveTemplate(config),
        writeTimeout = writeTimeout.resolveTemplate(config),
        writeBufferSize = writeBufferSize.resolveTemplate(config),
        keepAliveDuration = keepAliveDuration.resolveTemplate(config),
        keepAliveMessage = keepAliveMessage.resolveTemplate(config),
        keepAliveBytes = keepAliveBytes.resolveTemplate(config),
        shutdownGracePeriod = shutdownGracePeriod.resolveTemplate(config),
        flushTimeout = flushTimeout.resolveTemplate(config),
        tls = if (tls.resolveTemplate(config)) ({}) else null
    )
}