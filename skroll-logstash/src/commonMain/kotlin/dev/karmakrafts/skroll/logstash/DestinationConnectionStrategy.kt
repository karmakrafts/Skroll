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
import kotlin.random.Random
import kotlin.random.Random.Default
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Selects connection targets and optional rotation intervals on the appender's writer coroutine. */
@ExperimentalLoggingApi
interface DestinationConnectionStrategy {
    /**
     * Chooses the next index in `0 until destinationCount` when a connection is needed.
     *
     * @param destinationCount Number of configured targets, always positive.
     * @param previousIndex Last attempted target, or -1 before the first attempt or a primary retry reset.
     * @param connectionDuration Lifetime of the last closed connection, or null initially and after a failed attempt.
     */
    fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int
    /**
     * Returns the positive, finite lifetime for a connection to [destinationIndex], or null to disable rotation.
     * The default keeps connections until they fail or the appender stops.
     */
    fun connectionTTL(destinationIndex: Int): Duration? = null
}

/**
 * Tries destinations in order, returning to index zero after a sufficiently long-lived connection.
 * The writer also forces a primary retry whenever a secondary connection's lifetime expires.
 *
 * @property minConnectionTimeBeforePrimary Minimum previous connection lifetime that triggers a primary retry;
 * must be finite and nonnegative.
 * @property secondaryConnectionTTL Positive, finite lifetime for secondary connections, or null for no rotation.
 * The primary has no lifetime limit.
 */
@ExperimentalLoggingApi
class PreferPrimaryStrategy(
    val minConnectionTimeBeforePrimary: Duration = 10.seconds, val secondaryConnectionTTL: Duration? = null
) : DestinationConnectionStrategy {
    init {
        require(minConnectionTimeBeforePrimary.isFinite() && minConnectionTimeBeforePrimary >= Duration.ZERO)
        validateConnectionTTL(secondaryConnectionTTL)
    }

    override fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int =
        if (connectionDuration != null && connectionDuration >= minConnectionTimeBeforePrimary) 0
        else (previousIndex + 1) % destinationCount

    override fun connectionTTL(destinationIndex: Int): Duration? =
        if (destinationIndex == 0) null else secondaryConnectionTTL
}

/**
 * Advances one destination on each connection attempt, wrapping after the last target.
 *
 * @property connectionTTL Positive, finite lifetime for every connection, or null to disable rotation.
 */
@ExperimentalLoggingApi
class RoundRobinStrategy(val connectionTTL: Duration? = null) : DestinationConnectionStrategy {
    init {
        validateConnectionTTL(connectionTTL)
    }

    override fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int =
        (previousIndex + 1) % destinationCount

    override fun connectionTTL(destinationIndex: Int): Duration? = connectionTTL
}

/**
 * Chooses a random destination on each attempt; the previous target may be selected again.
 *
 * @property connectionTTL Positive, finite lifetime for every connection, or null to disable rotation.
 * @param random Random source used to select destination indices.
 */
@ExperimentalLoggingApi
class RandomDestinationStrategy(
    val connectionTTL: Duration? = null, private val random: Random = Default
) : DestinationConnectionStrategy {
    init {
        validateConnectionTTL(connectionTTL)
    }

    override fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int =
        random.nextInt(destinationCount)

    override fun connectionTTL(destinationIndex: Int): Duration? = connectionTTL
}

@ExperimentalLoggingApi
private fun validateConnectionTTL(duration: Duration?) {
    require(duration == null || duration.isFinite() && duration > Duration.ZERO) { "Connection TTL must be positive and finite" }
}