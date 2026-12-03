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

package dev.karmakrafts.skroll.config.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.config.SerializableConfig
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import dev.karmakrafts.skroll.logstash.DestinationConnectionStrategy
import dev.karmakrafts.skroll.logstash.PreferPrimaryStrategy
import dev.karmakrafts.skroll.logstash.RandomDestinationStrategy
import dev.karmakrafts.skroll.logstash.RoundRobinStrategy
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Built-in destination selection strategies for the Logstash TCP appender. */
@ExperimentalLoggingApi
@Serializable
sealed class LogstashConnectionStrategy {
    internal abstract fun asStrategy(config: SerializableConfig): DestinationConnectionStrategy

    @SerialName("prefer_primary")
    @Serializable
    data class PreferPrimary(
        @SerialName("min_connection_time_before_primary") val minConnectionTimeBeforePrimary: RefOrValue<Duration> = Value(
            10.seconds
        ), @SerialName("secondary_connection_ttl") val secondaryConnectionTTL: RefOrValue<Duration?> = Value(
            null
        )
    ) : LogstashConnectionStrategy() {
        override fun asStrategy(config: SerializableConfig): DestinationConnectionStrategy = PreferPrimaryStrategy(
            minConnectionTimeBeforePrimary.resolveTemplate(config), secondaryConnectionTTL.resolveTemplate(config)
        )
    }

    @SerialName("round_robin")
    @Serializable
    data class RoundRobin(
        @SerialName("connection_ttl") val connectionTTL: RefOrValue<Duration?> = Value(null)
    ) : LogstashConnectionStrategy() {
        override fun asStrategy(config: SerializableConfig): DestinationConnectionStrategy =
            RoundRobinStrategy(connectionTTL.resolveTemplate(config))
    }

    @SerialName("random")
    @Serializable
    data class Random(
        @SerialName("connection_ttl") val connectionTTL: RefOrValue<Duration?> = Value(null)
    ) : LogstashConnectionStrategy() {
        override fun asStrategy(config: SerializableConfig): DestinationConnectionStrategy =
            RandomDestinationStrategy(connectionTTL.resolveTemplate(config))
    }
}